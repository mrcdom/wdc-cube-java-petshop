package br.com.wdc.petshop.domain.unit;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

import br.com.wdc.framework.domain.criteria.ComparableCriterion;
import br.com.wdc.framework.domain.criteria.Criteria;
import br.com.wdc.framework.domain.criteria.Criterion;
import br.com.wdc.framework.domain.criteria.TextCriterion;

/** Search criteria for {@link Unit}. */
public class UnitCriteria implements Criteria {

    // :: Projection

    private Unit projection;

    public Unit projection() {
        return projection;
    }

    public UnitCriteria withProjection(Unit projection) {
        this.projection = projection;
        return this;
    }

    // :: Criteria

    private final ComparableCriterion<UnitCriteria, Long> unitId = new ComparableCriterion<>(this, "unitId");

    public ComparableCriterion<UnitCriteria, Long> unitId() {
        return unitId;
    }

    public boolean hasUnitId() {
        return unitId.isSet();
    }

    /** Shortcut for {@code unitId().eq(value)}; {@code null} does not filter. */
    public UnitCriteria withUnitId(Long value) {
        return value == null ? this : unitId().eq(value);
    }

    /** A condition on {@code unitId}, the fluent way: {@code withUnitId(unitId -> unitId.eq(value))}. */
    public UnitCriteria withUnitId(Consumer<ComparableCriterion<UnitCriteria, Long>> condition) {
        condition.accept(unitId);
        return this;
    }

    private final TextCriterion<UnitCriteria> name = new TextCriterion<>(this, "name");

    public TextCriterion<UnitCriteria> name() {
        return name;
    }

    public boolean hasName() {
        return name.isSet();
    }

    /** Shortcut for {@code name().eq(value)}; {@code null} does not filter. */
    public UnitCriteria withName(String value) {
        return value == null ? this : name().eq(value);
    }

    /** A condition on {@code name}, the fluent way: {@code withName(name -> name.eq(value))}. */
    public UnitCriteria withName(Consumer<TextCriterion<UnitCriteria>> condition) {
        condition.accept(name);
        return this;
    }

    @Override
    public List<Criterion<?, ?>> criterions() {
        return List.of(unitId, name);
    }

    // :: Alternative groups

    private List<UnitCriteria> anyOf = List.of();

    @Override
    public List<UnitCriteria> anyOf() {
        return anyOf;
    }

    public boolean hasAnyOf() {
        return !anyOf.isEmpty();
    }

    /** The alternative groups (see {@link Criteria#anyOf()}); replaces the previous ones. */
    public UnitCriteria withAnyOf(List<UnitCriteria> groups) {
        this.anyOf = groups == null ? List.of() : Collections.unmodifiableList(new ArrayList<>(groups));
        return this;
    }

    /** The alternative groups (see {@link Criteria#anyOf()}); replaces the previous ones. */
    public UnitCriteria withAnyOf(UnitCriteria... groups) {
        return withAnyOf(Arrays.asList(groups));
    }

    // :: Order By

    private OrderBy orderBy;

    public OrderBy orderBy() {
        return orderBy;
    }

    public UnitCriteria withOrderBy(OrderBy orderBy) {
        this.orderBy = orderBy;
        return this;
    }

    /** Provisioned orderings: each one a complete ordering, the tie broken by the key. */
    public enum OrderBy {
        /** The order the units were opened in: by key. */
        OPENING_ORDER,
        /** Alphabetical by name. */
        NAME_A_TO_Z,
    }
}
