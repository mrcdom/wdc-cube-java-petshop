package br.com.wdc.petshop.domain.user;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import br.com.wdc.framework.domain.criteria.ComparableCriterion;
import br.com.wdc.framework.domain.criteria.Criteria;
import br.com.wdc.framework.domain.criteria.Criterion;
import br.com.wdc.framework.domain.criteria.TextCriterion;
import br.com.wdc.petshop.domain.security.Profile;

/** Search criteria for {@link User}. */
public class UserCriteria implements Criteria {

    // :: Projection

    private User projection;

    public User projection() {
        return projection;
    }

    public UserCriteria withProjection(User projection) {
        this.projection = projection;
        return this;
    }

    // :: Criteria

    private final ComparableCriterion<UserCriteria, Long> userId = new ComparableCriterion<>(this, "userId");

    public ComparableCriterion<UserCriteria, Long> userId() {
        return userId;
    }

    public boolean hasUserId() {
        return userId.isSet();
    }

    /** Shortcut for {@code userId().eq(value)}; {@code null} does not filter. */
    public UserCriteria withUserId(Long value) {
        return value == null ? this : userId().eq(value);
    }

    /** The login as typed; compared by its key (case and spaces aside), as the sign-in does. */
    private final TextCriterion<UserCriteria> login = new TextCriterion<>(this, "login");

    public TextCriterion<UserCriteria> login() {
        return login;
    }

    public boolean hasLogin() {
        return login.isSet();
    }

    /** Shortcut for {@code login().eq(value)}; {@code null} does not filter. */
    public UserCriteria withLogin(String value) {
        return value == null ? this : login().eq(value);
    }

    private final TextCriterion<UserCriteria> name = new TextCriterion<>(this, "name");

    public TextCriterion<UserCriteria> name() {
        return name;
    }

    public boolean hasName() {
        return name.isSet();
    }

    /** Shortcut for {@code name().eq(value)}; {@code null} does not filter. */
    public UserCriteria withName(String value) {
        return value == null ? this : name().eq(value);
    }

    private final ComparableCriterion<UserCriteria, Profile> profile = new ComparableCriterion<>(this, "profile");

    public ComparableCriterion<UserCriteria, Profile> profile() {
        return profile;
    }

    public boolean hasProfile() {
        return profile.isSet();
    }

    /** Shortcut for {@code profile().eq(value)}; {@code null} does not filter. */
    public UserCriteria withProfile(Profile value) {
        return value == null ? this : profile().eq(value);
    }

    /** Users who work in this unit (one of theirs). */
    private final ComparableCriterion<UserCriteria, Long> unitId = new ComparableCriterion<>(this, "unitId");

    public ComparableCriterion<UserCriteria, Long> unitId() {
        return unitId;
    }

    public boolean hasUnitId() {
        return unitId.isSet();
    }

    /** Shortcut for {@code unitId().eq(value)}; {@code null} does not filter. */
    public UserCriteria withUnitId(Long value) {
        return value == null ? this : unitId().eq(value);
    }

    @Override
    public List<Criterion<?, ?>> criterions() {
        return List.of(userId, login, name, profile, unitId);
    }

    // :: Alternative groups

    private List<UserCriteria> anyOf = List.of();

    @Override
    public List<UserCriteria> anyOf() {
        return anyOf;
    }

    public boolean hasAnyOf() {
        return !anyOf.isEmpty();
    }

    /** The alternative groups (see {@link Criteria#anyOf()}); replaces the previous ones. */
    public UserCriteria withAnyOf(List<UserCriteria> groups) {
        this.anyOf = groups == null ? List.of() : Collections.unmodifiableList(new ArrayList<>(groups));
        return this;
    }

    /** The alternative groups (see {@link Criteria#anyOf()}); replaces the previous ones. */
    public UserCriteria withAnyOf(UserCriteria... groups) {
        return withAnyOf(Arrays.asList(groups));
    }

    // :: Order By

    private OrderBy orderBy;

    public OrderBy orderBy() {
        return orderBy;
    }

    public UserCriteria withOrderBy(OrderBy orderBy) {
        this.orderBy = orderBy;
        return this;
    }

    /** Provisioned orderings: each one a complete ordering, the tie broken by the key. */
    public enum OrderBy {
        /** Registration order: by key. */
        OLDEST_FIRST,
        /** Alphabetical by the person's name. */
        NAME_A_TO_Z,
    }
}
