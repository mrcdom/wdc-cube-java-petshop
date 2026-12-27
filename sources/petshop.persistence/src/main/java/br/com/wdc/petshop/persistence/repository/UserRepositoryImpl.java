package br.com.wdc.petshop.persistence.repository;

import static br.com.wdc.petshop.persistence.scheme.Sequences.SQ_USER;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_USER;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_USER_UNIT;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.jooq.Condition;
import org.jooq.SortField;
import org.jooq.impl.DSL;

import br.com.wdc.framework.api.security.ScramVerifier;
import br.com.wdc.framework.auth.AuthUsers;
import br.com.wdc.framework.domain.exception.InvalidRequestException;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.framework.domain.repository.Repository;
import br.com.wdc.framework.domain.repository.RowCap;
import br.com.wdc.framework.domain.security.AuthenticationService;
import br.com.wdc.framework.domain.security.LoginKey;
import br.com.wdc.framework.jooq.CriterionTranslator;
import br.com.wdc.framework.jooq.JsonChildQueryBuilder;
import br.com.wdc.framework.jooq.JsonQuery;
import br.com.wdc.framework.jooq.JsonQueryBuilder;
import br.com.wdc.petshop.domain.security.Profile;
import br.com.wdc.petshop.domain.unit.Unit;
import br.com.wdc.petshop.domain.user.User;
import br.com.wdc.petshop.domain.user.UserCriteria;
import br.com.wdc.petshop.domain.user.UserRepository;
import br.com.wdc.petshop.persistence.scheme.tables.EnUser;

/**
 * The staff: {@code EN_USER}, with the units of each member in {@code EN_USER_UNIT}. A change of what a user's sessions
 * stand on (the login, the password's verifier, the profile) and a user's deletion end their sessions once the change
 * commits (framework ADR 0035, 0105).
 */
public class UserRepositoryImpl extends BaseRepositoryImpl implements UserRepository {

    // @formatter:off
    public static final JsonQuery<User, EnUser> QUERY = new JsonQueryBuilder<User, EnUser>()
            .setAlias("us")
            .setBeanFactory(User::new)
            .setTableFactory(EN_USER::as)
            .setDSLContextSupplier(UserRepositoryImpl::dsl)
            .setOrdering(UserRepositoryImpl::orderingOf)
            .addI64("id",       u -> u.id(),       (u, v) -> u.withId(v),       t -> t.ID)
            .addStr("login",    u -> u.login(),    (u, v) -> u.withLogin(v),    t -> t.LOGIN)
            .addStr("name",     u -> u.name(),     (u, v) -> u.withName(v),     t -> t.NAME)
            .addStr("password", u -> u.password(), (u, v) -> u.withPassword(v), t -> t.PASSWORD)
            .addEnm("profile",  u -> u.profile(),  (u, v) -> u.withProfile(v),  Profile.class, Profile::valueOf, t -> t.PROFILE)
            .lazy(qb -> qb
                    // the units the user works in, through EN_USER_UNIT
                    .addBeanListField("units", u -> u.units(), (u, v) -> u.withUnits(v), UnitRepositoryImpl.QUERY, cq -> {
                        var user = cq.getSuperTable();
                        var unit = cq.getChildTable();
                        cq.dsl().where()
                                .and(DSL.exists(DSL.selectOne()
                                        .from(EN_USER_UNIT)
                                        .where(EN_USER_UNIT.USER_ID.eq(user.ID))
                                        .and(EN_USER_UNIT.UNIT_ID.eq(unit.ID))))
                                .and(UnitRepositoryImpl.applyConditions(cq));
                    }))
            .build();
    // @formatter:on

    /** The ordering asked for, the tie broken by the key; by key when none is asked for. */
    /** The conditions of a child collection of users, as another repository reads them (a note's author). */
    public static Condition applyConditions(JsonChildQueryBuilder<?, EnUser> cq) {
        if (cq.getCriteria() instanceof UserCriteria criteria) {
            return new ApplyConditions(cq.getChildTable()).apply(criteria);
        }
        return DSL.noCondition();
    }

    public static List<SortField<?>> orderingOf(EnUser t, Object criteria) {
        if (!(criteria instanceof UserCriteria userCriteria) || userCriteria.orderBy() == null) {
            return List.of(t.ID.asc());
        }
        return switch (userCriteria.orderBy()) {
        case OLDEST_FIRST -> List.of(t.ID.asc());
        case NAME_A_TO_Z -> List.of(t.NAME.asc(), t.ID.asc());
        };
    }

    /** What a user's sessions stand on, as one digest: it changes when the login, the profile or the verifier does. */
    public static String sessionStampOf(String login, String profile, String verifier) {
        return AuthUsers.stamp(login, profile, verifier);
    }

    @Override
    public int count(UserCriteria criteria) {
        return dsl().selectCount()
                .from(EN_USER)
                .where(new ApplyConditions(EN_USER).apply(criteria))
                .fetchOne()
                .value1();
    }

    @Override
    public List<User> fetch(UserCriteria criteria, int offset, int limit) {
        var queryLimit = RowCap.queryLimit(offset, limit);
        var projection = criteria != null && criteria.projection() != null ? criteria.projection() : newProjection();
        return RowCap.fetched(limit, QUERY.fetchToList(projection, (t, q) -> {
            var step = q.where(new ApplyConditions(t).apply(criteria));
            step.orderBy(orderingOf(t, criteria));
            step.limit(queryLimit);
            if (offset > 0) {
                step.offset(offset);
            }
        }));
    }

    @Override
    public boolean insert(User user) {
        requireLogin(user.login());
        requireVerifier(user.password());
        if (user.name() == null || user.profile() == null) {
            throw new InvalidRequestException("A user has a name and a profile");
        }
        var dsl = dsl();
        if (user.id() == null) {
            user.withId(dsl.nextval(SQ_USER));
        }
        var inserted = dsl.insertInto(EN_USER)
                .set(EN_USER.ID, user.id())
                .set(EN_USER.LOGIN, user.login())
                .set(EN_USER.LOGIN_KEY, LoginKey.of(user.login()))
                .set(EN_USER.NAME, user.name())
                .set(EN_USER.PASSWORD, user.password())
                .set(EN_USER.PROFILE, user.profile()
                        .name())
                .execute() > 0;
        if (inserted) {
            writeUnits(user.id(), user.units());
        }
        return inserted;
    }

    @Override
    public boolean update(User newBean, User oldBean, User projection) {
        if (newBean == null) {
            throw new InvalidRequestException("update of User without the new state");
        }
        requireKey(newBean.id(), "update of User");
        if (projection == null) {
            // the password too: a read leaves it out, but an update that carries one means to write it
            projection = newProjection().withPassword(ProjectionValues.INSTANCE.str);
            if (oldBean == null) {
                oldBean = new User();
            }
        }
        var step = dsl().update(EN_USER)
                .set(EN_USER.ID, newBean.id());
        var changes = false;
        var sessionsStale = false;
        if (Repository.changed(newBean, oldBean, projection, User::login)) {
            requireLogin(newBean.login());
            step.set(EN_USER.LOGIN, newBean.login());
            step.set(EN_USER.LOGIN_KEY, LoginKey.of(newBean.login()));
            changes = true;
            sessionsStale = true;
        }
        if (newBean.password() != null && Repository.changed(newBean, oldBean, projection, User::password)) {
            requireVerifier(newBean.password());
            step.set(EN_USER.PASSWORD, newBean.password());
            changes = true;
            sessionsStale = true;
        }
        if (newBean.name() != null && Repository.changed(newBean, oldBean, projection, User::name)) {
            step.set(EN_USER.NAME, newBean.name());
            changes = true;
        }
        if (newBean.profile() != null && Repository.changed(newBean, oldBean, projection, User::profile)) {
            step.set(EN_USER.PROFILE, newBean.profile()
                    .name());
            changes = true;
            sessionsStale = true;
        }
        var updated = changes && step.where(EN_USER.ID.eq(newBean.id()))
                .execute() > 0;
        if (newBean.units() != null && Repository.changed(newBean, oldBean, projection, User::units)) {
            dsl().deleteFrom(EN_USER_UNIT)
                    .where(EN_USER_UNIT.USER_ID.eq(newBean.id()))
                    .execute();
            writeUnits(newBean.id(), newBean.units());
            updated = true;
        }
        if (updated && sessionsStale) {
            endSessionsOf(newBean.id());
        }
        return updated;
    }

    @Override
    public int delete(UserCriteria criteria) {
        requireFilter("User", criteria);
        var ids = dsl().select(EN_USER.ID)
                .from(EN_USER)
                .where(new ApplyConditions(EN_USER).apply(criteria))
                .fetch(EN_USER.ID);
        ids.forEach(UserRepositoryImpl::endSessionsOf);
        return ids.isEmpty() ? 0
                : dsl().deleteFrom(EN_USER)
                        .where(EN_USER.ID.in(ids))
                        .execute();
    }

    // :: Internal

    private static void writeUnits(Long userId, List<Unit> units) {
        if (units == null || units.isEmpty()) {
            return;
        }
        var insert = dsl().insertInto(EN_USER_UNIT, EN_USER_UNIT.USER_ID, EN_USER_UNIT.POSITION, EN_USER_UNIT.UNIT_ID);
        for (int i = 0; i < units.size(); i++) {
            insert = insert.values(userId, i, requireKey(units.get(i)
                    .id(), "a unit of a user"));
        }
        insert.execute();
    }

    /** A login the sign-in can find: not blank, and its key no longer than the column. */
    private static void requireLogin(String login) {
        if (login == null || login.isBlank()) {
            throw new InvalidRequestException("A user has a login");
        }
        if (login.length() > LoginKey.MAX_LENGTH || LoginKey.of(login)
                .length() > LoginKey.MAX_LENGTH) {
            throw new InvalidRequestException("The login is longer than " + LoginKey.MAX_LENGTH + " characters");
        }
    }

    /** {@code EN_USER.PASSWORD} holds SCRAM verifiers ({@code PasswordVerifiers}), never a password as typed. */
    private static void requireVerifier(String password) {
        if (password == null || ScramVerifier.parse(password) == null) {
            throw new InvalidRequestException("The password is stored as its SCRAM verifier, never as it is typed");
        }
    }

    /** Ends the user's sessions once the change commits. */
    private static void endSessionsOf(Long userId) {
        var auth = AuthenticationService.BEAN.get();
        if (auth != null) {
            auth.endSessionsOf(userId);
        }
    }

    static final class ApplyConditions {

        private final EnUser enUser;

        ApplyConditions(EnUser t) {
            this.enUser = t;
        }

        Condition apply(UserCriteria criteria) {
            if (criteria == null) {
                return DSL.noCondition();
            }
            var conditions = new ArrayList<Condition>(Arrays.asList(
                    CriterionTranslator.translate(enUser.ID, criteria.userId()),
                    CriterionTranslator.translate(enUser.LOGIN_KEY, criteria.login(), LoginKey::of),
                    CriterionTranslator.translate(enUser.NAME, criteria.name()),
                    CriterionTranslator.translate(enUser.PROFILE, criteria.profile(), Profile::name),
                    CriterionTranslator.anyOf(criteria.anyOf(), this::apply)));
            if (criteria.hasUnitId()) {
                conditions.add(DSL.exists(DSL.selectOne()
                        .from(EN_USER_UNIT)
                        .where(EN_USER_UNIT.USER_ID.eq(enUser.ID))
                        .and(CriterionTranslator.translate(EN_USER_UNIT.UNIT_ID, criteria.unitId()))));
            }
            return CriterionTranslator.and(conditions);
        }
    }
}
