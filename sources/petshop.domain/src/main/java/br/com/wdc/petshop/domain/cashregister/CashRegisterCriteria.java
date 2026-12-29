package br.com.wdc.petshop.domain.cashregister;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

import br.com.wdc.framework.domain.criteria.ComparableCriterion;
import br.com.wdc.framework.domain.criteria.Criteria;
import br.com.wdc.framework.domain.criteria.Criterion;

/** The cash registers' criteria. */
public class CashRegisterCriteria implements Criteria {

    // :: Projection

    private CashRegister projection;

    public CashRegister projection() {
        return projection;
    }

    public CashRegisterCriteria withProjection(CashRegister projection) {
        this.projection = projection;
        return this;
    }

    // :: Criteria

    private final ComparableCriterion<CashRegisterCriteria, Long> cashId = new ComparableCriterion<>(this, "cashId");

    public ComparableCriterion<CashRegisterCriteria, Long> cashId() {
        return cashId;
    }

    public boolean hasCashId() {
        return cashId.isSet();
    }

    /** Shortcut for {@code cashId().eq(value)}; {@code null} does not filter. */
    public CashRegisterCriteria withCashId(Long value) {
        return value == null ? this : cashId().eq(value);
    }

    /** A condition on {@code cashId}, the fluent way: {@code withCashId(cashId -> cashId.eq(value))}. */
    public CashRegisterCriteria withCashId(Consumer<ComparableCriterion<CashRegisterCriteria, Long>> condition) {
        condition.accept(cashId);
        return this;
    }

    private final ComparableCriterion<CashRegisterCriteria, Long> unitId = new ComparableCriterion<>(this, "unitId");

    public ComparableCriterion<CashRegisterCriteria, Long> unitId() {
        return unitId;
    }

    public boolean hasUnitId() {
        return unitId.isSet();
    }

    /** Shortcut for {@code unitId().eq(value)}; {@code null} does not filter. */
    public CashRegisterCriteria withUnitId(Long value) {
        return value == null ? this : unitId().eq(value);
    }

    /** A condition on {@code unitId}, the fluent way: {@code withUnitId(unitId -> unitId.eq(value))}. */
    public CashRegisterCriteria withUnitId(Consumer<ComparableCriterion<CashRegisterCriteria, Long>> condition) {
        condition.accept(unitId);
        return this;
    }

    private final ComparableCriterion<CashRegisterCriteria, LocalDate> date = new ComparableCriterion<>(this, "date");

    public ComparableCriterion<CashRegisterCriteria, LocalDate> date() {
        return date;
    }

    public boolean hasDate() {
        return date.isSet();
    }

    /** Shortcut for {@code date().eq(value)}; {@code null} does not filter. */
    public CashRegisterCriteria withDate(LocalDate value) {
        return value == null ? this : date().eq(value);
    }

    /** A condition on {@code date}, the fluent way: {@code withDate(date -> date.eq(value))}. */
    public CashRegisterCriteria withDate(Consumer<ComparableCriterion<CashRegisterCriteria, LocalDate>> condition) {
        condition.accept(date);
        return this;
    }

    /** Whether it is still open (no closing yet). */
    private final ComparableCriterion<CashRegisterCriteria, Boolean> open = new ComparableCriterion<>(this, "open");

    public ComparableCriterion<CashRegisterCriteria, Boolean> open() {
        return open;
    }

    public boolean hasOpen() {
        return open.isSet();
    }

    /** Shortcut for {@code open().eq(value)}; {@code null} does not filter. */
    public CashRegisterCriteria withOpen(Boolean value) {
        return value == null ? this : open().eq(value);
    }

    /** A condition on {@code open}, the fluent way: {@code withOpen(open -> open.eq(value))}. */
    public CashRegisterCriteria withOpen(Consumer<ComparableCriterion<CashRegisterCriteria, Boolean>> condition) {
        condition.accept(open);
        return this;
    }

    @Override
    public List<Criterion<?, ?>> criterions() {
        return List.of(cashId, unitId, date, open);
    }

    // :: Alternative groups

    private List<CashRegisterCriteria> anyOf = List.of();

    @Override
    public List<CashRegisterCriteria> anyOf() {
        return anyOf;
    }

    public boolean hasAnyOf() {
        return !anyOf.isEmpty();
    }

    /** The alternative groups (see {@link Criteria#anyOf()}); replaces the previous ones. */
    public CashRegisterCriteria withAnyOf(List<CashRegisterCriteria> groups) {
        this.anyOf = groups == null ? List.of() : Collections.unmodifiableList(new ArrayList<>(groups));
        return this;
    }

    /** The alternative groups (see {@link Criteria#anyOf()}); replaces the previous ones. */
    public CashRegisterCriteria withAnyOf(CashRegisterCriteria... groups) {
        return withAnyOf(Arrays.asList(groups));
    }

    // :: Order By

    private OrderBy orderBy;

    public OrderBy orderBy() {
        return orderBy;
    }

    public CashRegisterCriteria withOrderBy(OrderBy orderBy) {
        this.orderBy = orderBy;
        return this;
    }

    /** Provisioned orderings: each one a complete ordering, the tie broken by the key. */
    public enum OrderBy {
        /** The most recent day first (a unit's registers). */
        MOST_RECENT_FIRST,
    }
}
