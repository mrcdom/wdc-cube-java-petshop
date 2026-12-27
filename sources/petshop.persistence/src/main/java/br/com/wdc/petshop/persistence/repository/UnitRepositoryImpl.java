package br.com.wdc.petshop.persistence.repository;

import static br.com.wdc.petshop.persistence.scheme.Sequences.SQ_UNIT;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_UNIT;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_UNIT_HOLIDAY;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_UNIT_HOURS;

import java.util.Arrays;
import java.util.List;

import org.jooq.Condition;
import org.jooq.SortField;
import org.jooq.impl.DSL;

import br.com.wdc.framework.domain.exception.InvalidRequestException;
import br.com.wdc.framework.domain.repository.Repository;
import br.com.wdc.framework.domain.repository.RowCap;
import br.com.wdc.framework.jooq.CriterionTranslator;
import br.com.wdc.framework.jooq.JsonChildQueryBuilder;
import br.com.wdc.framework.jooq.JsonQuery;
import br.com.wdc.framework.jooq.JsonQueryBuilder;
import br.com.wdc.petshop.domain.unit.Unit;
import br.com.wdc.petshop.domain.unit.UnitCriteria;
import br.com.wdc.petshop.domain.unit.UnitHoliday;
import br.com.wdc.petshop.domain.unit.UnitHours;
import br.com.wdc.petshop.domain.unit.UnitRepository;
import br.com.wdc.petshop.persistence.scheme.tables.EnUnit;
import br.com.wdc.petshop.persistence.scheme.tables.EnUnitHoliday;
import br.com.wdc.petshop.persistence.scheme.tables.EnUnitHours;

public class UnitRepositoryImpl extends BaseRepositoryImpl implements UnitRepository {

    // @formatter:off
    /** A unit's hours, by weekday. */
    static final JsonQuery<UnitHours, EnUnitHours> HOURS = new JsonQueryBuilder<UnitHours, EnUnitHours>()
            .setAlias("uh")
            .setBeanFactory(UnitHours::new)
            .setTableFactory(EN_UNIT_HOURS::as)
            .setDSLContextSupplier(UnitRepositoryImpl::dsl)
            .setOrdering((t, criteria) -> List.of(t.WEEKDAY.asc()))
            .addI32("weekday",  h -> h.weekday(),  (h, v) -> h.withWeekday(v),  t -> t.WEEKDAY)
            .addTim("opensAt",  h -> h.opensAt(),  (h, v) -> h.withOpensAt(v),  t -> t.OPENS_AT)
            .addTim("closesAt", h -> h.closesAt(), (h, v) -> h.withClosesAt(v), t -> t.CLOSES_AT)
            .build();

    /** A unit's holidays, by day. */
    static final JsonQuery<UnitHoliday, EnUnitHoliday> HOLIDAYS = new JsonQueryBuilder<UnitHoliday, EnUnitHoliday>()
            .setAlias("uy")
            .setBeanFactory(UnitHoliday::new)
            .setTableFactory(EN_UNIT_HOLIDAY::as)
            .setDSLContextSupplier(UnitRepositoryImpl::dsl)
            .setOrdering((t, criteria) -> List.of(t.DAY.asc()))
            .addDay("day", h -> h.day(), (h, v) -> h.withDay(v), t -> t.DAY)
            .build();
    public static final JsonQuery<Unit, EnUnit> QUERY = new JsonQueryBuilder<Unit, EnUnit>()
            .setAlias("un")
            .setBeanFactory(Unit::new)
            .setTableFactory(EN_UNIT::as)
            .setDSLContextSupplier(UnitRepositoryImpl::dsl)
            .setOrdering(UnitRepositoryImpl::orderingOf)
            .addI64("id",          u -> u.id(),          (u, v) -> u.withId(v),          t -> t.ID)
            .addStr("name",        u -> u.name(),        (u, v) -> u.withName(v),        t -> t.NAME)
            .addStr("city",        u -> u.city(),        (u, v) -> u.withCity(v),        t -> t.CITY)
            .addStr("state",       u -> u.state(),       (u, v) -> u.withState(v),       t -> t.STATE)
            .addF64("latitude",    u -> u.latitude(),    (u, v) -> u.withLatitude(v),    t -> t.LATITUDE)
            .addF64("longitude",   u -> u.longitude(),   (u, v) -> u.withLongitude(v),   t -> t.LONGITUDE)
            .addI64("monthlyGoal", u -> u.monthlyGoal(), (u, v) -> u.withMonthlyGoal(v), t -> t.MONTHLY_GOAL)
            .lazy(qb -> qb
                    .addBeanListField("hours", u -> u.hours(), (u, v) -> u.withHours(v), HOURS,
                            cq -> cq.where()
                                    .and(cq.getChildTable().UNIT_ID.eq(cq.getSuperTable().ID)))
                    .addBeanListField("holidays", u -> u.holidays(), (u, v) -> u.withHolidays(v), HOLIDAYS,
                            cq -> cq.where()
                                    .and(cq.getChildTable().UNIT_ID.eq(cq.getSuperTable().ID))))
            .build();

    // @formatter:on

    private static final OwnedChildren<org.jooq.Record> OWNED_HOURS = new OwnedChildren<>(EN_UNIT_HOURS,
            EN_UNIT_HOURS.UNIT_ID);

    private static final OwnedChildren<org.jooq.Record> OWNED_HOLIDAYS = new OwnedChildren<>(EN_UNIT_HOLIDAY,
            EN_UNIT_HOLIDAY.UNIT_ID);

    private static java.util.Map<org.jooq.Field<?>, Object> hoursRow(UnitHours hours, Integer position) {
        return java.util.Map.of(EN_UNIT_HOURS.WEEKDAY, hours.weekday(), EN_UNIT_HOURS.OPENS_AT, hours.opensAt(),
                EN_UNIT_HOURS.CLOSES_AT, hours.closesAt());
    }

    private static java.util.Map<org.jooq.Field<?>, Object> holidayRow(UnitHoliday holiday, Integer position) {
        return java.util.Map.of(EN_UNIT_HOLIDAY.DAY, holiday.day());
    }

    private static List<String> hoursOf(Unit unit) {
        return unit.hours() == null ? null : unit.hours()
                .stream()
                .map(h -> h.weekday() + " " + h.opensAt() + " " + h.closesAt())
                .toList();
    }

    private static List<java.time.LocalDate> holidaysOf(Unit unit) {
        return unit.holidays() == null ? null : unit.holidays()
                .stream()
                .map(UnitHoliday::day)
                .toList();
    }

    /** The ordering asked for, the tie broken by the key; by key when none is asked for (or the criteria is another's). */
    public static List<SortField<?>> orderingOf(EnUnit t, Object criteria) {
        if (!(criteria instanceof UnitCriteria unitCriteria) || unitCriteria.orderBy() == null) {
            return List.of(t.ID.asc());
        }
        return switch (unitCriteria.orderBy()) {
        case OPENING_ORDER -> List.of(t.ID.asc());
        case NAME_A_TO_Z -> List.of(t.NAME.asc(), t.ID.asc());
        };
    }

    /** The conditions of a child collection of units, as another repository reads them. */
    public static Condition applyConditions(JsonChildQueryBuilder<?, EnUnit> cq) {
        if (cq.getCriteria() instanceof UnitCriteria criteria) {
            return new ApplyConditions(cq.getChildTable()).apply(criteria);
        }
        return DSL.noCondition();
    }

    @Override
    public int count(UnitCriteria criteria) {
        return dsl().selectCount()
                .from(EN_UNIT)
                .where(new ApplyConditions(EN_UNIT).apply(criteria))
                .fetchOne()
                .value1();
    }

    @Override
    public List<Unit> fetch(UnitCriteria criteria, int offset, int limit) {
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
    public boolean insert(Unit unit) {
        var dsl = dsl();
        if (unit.id() == null) {
            unit.withId(dsl.nextval(SQ_UNIT));
        }
        var inserted = dsl.insertInto(EN_UNIT)
                .set(EN_UNIT.ID, unit.id())
                .set(EN_UNIT.NAME, unit.name())
                .set(EN_UNIT.CITY, unit.city())
                .set(EN_UNIT.STATE, unit.state())
                .set(EN_UNIT.LATITUDE, unit.latitude())
                .set(EN_UNIT.LONGITUDE, unit.longitude())
                .set(EN_UNIT.MONTHLY_GOAL, unit.monthlyGoal() != null ? unit.monthlyGoal() : 0L)
                .execute() > 0;
        if (inserted) {
            OWNED_HOURS.insert(dsl, unit.id(), unit.hours(), UnitRepositoryImpl::hoursRow);
            OWNED_HOLIDAYS.insert(dsl, unit.id(), unit.holidays(), UnitRepositoryImpl::holidayRow);
        }
        return inserted;
    }

    @Override
    public boolean update(Unit newBean, Unit oldBean, Unit projection) {
        if (newBean == null) {
            throw new InvalidRequestException("update of Unit without the new state");
        }
        requireKey(newBean.id(), "update of Unit");
        if (projection == null) {
            projection = newProjection();
            if (oldBean == null) {
                oldBean = new Unit();
            }
        }
        var step = dsl().update(EN_UNIT)
                .set(EN_UNIT.ID, newBean.id());
        var changes = false;
        if (Repository.changed(newBean, oldBean, projection, Unit::name)) {
            step.set(EN_UNIT.NAME, newBean.name());
            changes = true;
        }
        if (Repository.changed(newBean, oldBean, projection, Unit::city)) {
            step.set(EN_UNIT.CITY, newBean.city());
            changes = true;
        }
        if (Repository.changed(newBean, oldBean, projection, Unit::state)) {
            step.set(EN_UNIT.STATE, newBean.state());
            changes = true;
        }
        if (Repository.changed(newBean, oldBean, projection, Unit::latitude)) {
            step.set(EN_UNIT.LATITUDE, newBean.latitude());
            changes = true;
        }
        if (Repository.changed(newBean, oldBean, projection, Unit::longitude)) {
            step.set(EN_UNIT.LONGITUDE, newBean.longitude());
            changes = true;
        }
        if (Repository.changed(newBean, oldBean, projection, Unit::monthlyGoal) && newBean.monthlyGoal() != null) {
            step.set(EN_UNIT.MONTHLY_GOAL, newBean.monthlyGoal());
            changes = true;
        }
        var updated = changes && step.where(EN_UNIT.ID.eq(newBean.id()))
                .execute() > 0;
        // the hours and the holidays: rewritten when projected and changed
        var dsl = dsl();
        if (projection.hours() != null && !java.util.Objects.equals(hoursOf(newBean), hoursOf(oldBean))) {
            OWNED_HOURS.replace(dsl, newBean.id(), newBean.hours(), UnitRepositoryImpl::hoursRow);
            updated = true;
        }
        if (projection.holidays() != null && !java.util.Objects.equals(holidaysOf(newBean), holidaysOf(oldBean))) {
            OWNED_HOLIDAYS.replace(dsl, newBean.id(), newBean.holidays(), UnitRepositoryImpl::holidayRow);
            updated = true;
        }
        return updated;
    }

    @Override
    public int delete(UnitCriteria criteria) {
        requireFilter("Unit", criteria);
        var dsl = dsl();
        var where = new ApplyConditions(EN_UNIT).apply(criteria);
        var ids = DSL.select(EN_UNIT.ID)
                .from(EN_UNIT)
                .where(where);
        OWNED_HOURS.deleteOf(dsl, ids);
        OWNED_HOLIDAYS.deleteOf(dsl, ids);
        return dsl.deleteFrom(EN_UNIT)
                .where(where)
                .execute();
    }

    static final class ApplyConditions {

        private final EnUnit enUnit;

        ApplyConditions(EnUnit t) {
            this.enUnit = t;
        }

        Condition apply(UnitCriteria criteria) {
            if (criteria == null) {
                return DSL.noCondition();
            }
            return CriterionTranslator.and(Arrays.asList(
                    CriterionTranslator.translate(enUnit.ID, criteria.unitId()),
                    CriterionTranslator.translate(enUnit.NAME, criteria.name()),
                    CriterionTranslator.anyOf(criteria.anyOf(), this::apply)));
        }
    }
}
