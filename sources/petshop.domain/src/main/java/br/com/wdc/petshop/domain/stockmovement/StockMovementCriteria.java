package br.com.wdc.petshop.domain.stockmovement;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

import br.com.wdc.framework.domain.criteria.ComparableCriterion;
import br.com.wdc.framework.domain.criteria.Criteria;
import br.com.wdc.framework.domain.criteria.Criterion;

/** The stock movements' criteria. */
public class StockMovementCriteria implements Criteria {

    // :: Projection

    private StockMovement projection;

    public StockMovement projection() {
        return projection;
    }

    public StockMovementCriteria withProjection(StockMovement projection) {
        this.projection = projection;
        return this;
    }

    // :: Criteria

    private final ComparableCriterion<StockMovementCriteria, Long> movementId = new ComparableCriterion<>(this,
            "movementId");

    public ComparableCriterion<StockMovementCriteria, Long> movementId() {
        return movementId;
    }

    public boolean hasMovementId() {
        return movementId.isSet();
    }

    /** Shortcut for {@code movementId().eq(value)}; {@code null} does not filter. */
    public StockMovementCriteria withMovementId(Long value) {
        return value == null ? this : movementId().eq(value);
    }

    /**
     * A condition on {@code movementId}, the fluent way: {@code withMovementId(movementId -> movementId.eq(value))}.
     */
    public StockMovementCriteria withMovementId(Consumer<ComparableCriterion<StockMovementCriteria, Long>> condition) {
        condition.accept(movementId);
        return this;
    }

    private final ComparableCriterion<StockMovementCriteria, Long> productId = new ComparableCriterion<>(this,
            "productId");

    public ComparableCriterion<StockMovementCriteria, Long> productId() {
        return productId;
    }

    public boolean hasProductId() {
        return productId.isSet();
    }

    /** Shortcut for {@code productId().eq(value)}; {@code null} does not filter. */
    public StockMovementCriteria withProductId(Long value) {
        return value == null ? this : productId().eq(value);
    }

    /** A condition on {@code productId}, the fluent way: {@code withProductId(productId -> productId.eq(value))}. */
    public StockMovementCriteria withProductId(Consumer<ComparableCriterion<StockMovementCriteria, Long>> condition) {
        condition.accept(productId);
        return this;
    }

    private final ComparableCriterion<StockMovementCriteria, Long> unitId = new ComparableCriterion<>(this, "unitId");

    public ComparableCriterion<StockMovementCriteria, Long> unitId() {
        return unitId;
    }

    public boolean hasUnitId() {
        return unitId.isSet();
    }

    /** Shortcut for {@code unitId().eq(value)}; {@code null} does not filter. */
    public StockMovementCriteria withUnitId(Long value) {
        return value == null ? this : unitId().eq(value);
    }

    /** A condition on {@code unitId}, the fluent way: {@code withUnitId(unitId -> unitId.eq(value))}. */
    public StockMovementCriteria withUnitId(Consumer<ComparableCriterion<StockMovementCriteria, Long>> condition) {
        condition.accept(unitId);
        return this;
    }

    private final ComparableCriterion<StockMovementCriteria, StockMovementKind> kind = new ComparableCriterion<>(this,
            "kind");

    public ComparableCriterion<StockMovementCriteria, StockMovementKind> kind() {
        return kind;
    }

    public boolean hasKind() {
        return kind.isSet();
    }

    /** Shortcut for {@code kind().eq(value)}; {@code null} does not filter. */
    public StockMovementCriteria withKind(StockMovementKind value) {
        return value == null ? this : kind().eq(value);
    }

    /** A condition on {@code kind}, the fluent way: {@code withKind(kind -> kind.eq(value))}. */
    public StockMovementCriteria withKind(
            Consumer<ComparableCriterion<StockMovementCriteria, StockMovementKind>> condition) {
        condition.accept(kind);
        return this;
    }

    private final ComparableCriterion<StockMovementCriteria, LocalDateTime> at = new ComparableCriterion<>(this, "at");

    public ComparableCriterion<StockMovementCriteria, LocalDateTime> at() {
        return at;
    }

    public boolean hasAt() {
        return at.isSet();
    }

    /** Shortcut for {@code at().eq(value)}; {@code null} does not filter. */
    public StockMovementCriteria withAt(LocalDateTime value) {
        return value == null ? this : at().eq(value);
    }

    /** A condition on {@code at}, the fluent way: {@code withAt(at -> at.eq(value))}. */
    public StockMovementCriteria withAt(Consumer<ComparableCriterion<StockMovementCriteria, LocalDateTime>> condition) {
        condition.accept(at);
        return this;
    }

    @Override
    public List<Criterion<?, ?>> criterions() {
        return List.of(movementId, productId, unitId, kind, at);
    }

    // :: Alternative groups

    private List<StockMovementCriteria> anyOf = List.of();

    @Override
    public List<StockMovementCriteria> anyOf() {
        return anyOf;
    }

    public boolean hasAnyOf() {
        return !anyOf.isEmpty();
    }

    /** The alternative groups (see {@link Criteria#anyOf()}); replaces the previous ones. */
    public StockMovementCriteria withAnyOf(List<StockMovementCriteria> groups) {
        this.anyOf = groups == null ? List.of() : Collections.unmodifiableList(new ArrayList<>(groups));
        return this;
    }

    /** The alternative groups (see {@link Criteria#anyOf()}); replaces the previous ones. */
    public StockMovementCriteria withAnyOf(StockMovementCriteria... groups) {
        return withAnyOf(Arrays.asList(groups));
    }

    // :: Order By

    private OrderBy orderBy;

    public OrderBy orderBy() {
        return orderBy;
    }

    public StockMovementCriteria withOrderBy(OrderBy orderBy) {
        this.orderBy = orderBy;
        return this;
    }

    /** Provisioned orderings: each one a complete ordering, the tie broken by the key. */
    public enum OrderBy {
        /** The most recent first (a unit's movements); the same minute by key. */
        MOST_RECENT_FIRST,
    }
}
