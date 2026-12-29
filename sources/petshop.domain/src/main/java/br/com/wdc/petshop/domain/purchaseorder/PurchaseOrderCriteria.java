package br.com.wdc.petshop.domain.purchaseorder;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

import br.com.wdc.framework.domain.criteria.ComparableCriterion;
import br.com.wdc.framework.domain.criteria.Criteria;
import br.com.wdc.framework.domain.criteria.Criterion;

/** The purchase orders' criteria. */
public class PurchaseOrderCriteria implements Criteria {

    // :: Projection

    private PurchaseOrder projection;

    public PurchaseOrder projection() {
        return projection;
    }

    public PurchaseOrderCriteria withProjection(PurchaseOrder projection) {
        this.projection = projection;
        return this;
    }

    // :: Criteria

    private final ComparableCriterion<PurchaseOrderCriteria, Long> orderId = new ComparableCriterion<>(this, "orderId");

    public ComparableCriterion<PurchaseOrderCriteria, Long> orderId() {
        return orderId;
    }

    public boolean hasOrderId() {
        return orderId.isSet();
    }

    /** Shortcut for {@code orderId().eq(value)}; {@code null} does not filter. */
    public PurchaseOrderCriteria withOrderId(Long value) {
        return value == null ? this : orderId().eq(value);
    }

    /** A condition on {@code orderId}, the fluent way: {@code withOrderId(orderId -> orderId.eq(value))}. */
    public PurchaseOrderCriteria withOrderId(Consumer<ComparableCriterion<PurchaseOrderCriteria, Long>> condition) {
        condition.accept(orderId);
        return this;
    }

    private final ComparableCriterion<PurchaseOrderCriteria, Long> supplierId = new ComparableCriterion<>(this,
            "supplierId");

    public ComparableCriterion<PurchaseOrderCriteria, Long> supplierId() {
        return supplierId;
    }

    public boolean hasSupplierId() {
        return supplierId.isSet();
    }

    /** Shortcut for {@code supplierId().eq(value)}; {@code null} does not filter. */
    public PurchaseOrderCriteria withSupplierId(Long value) {
        return value == null ? this : supplierId().eq(value);
    }

    /**
     * A condition on {@code supplierId}, the fluent way: {@code withSupplierId(supplierId -> supplierId.eq(value))}.
     */
    public PurchaseOrderCriteria withSupplierId(Consumer<ComparableCriterion<PurchaseOrderCriteria, Long>> condition) {
        condition.accept(supplierId);
        return this;
    }

    private final ComparableCriterion<PurchaseOrderCriteria, Long> unitId = new ComparableCriterion<>(this, "unitId");

    public ComparableCriterion<PurchaseOrderCriteria, Long> unitId() {
        return unitId;
    }

    public boolean hasUnitId() {
        return unitId.isSet();
    }

    /** Shortcut for {@code unitId().eq(value)}; {@code null} does not filter. */
    public PurchaseOrderCriteria withUnitId(Long value) {
        return value == null ? this : unitId().eq(value);
    }

    /** A condition on {@code unitId}, the fluent way: {@code withUnitId(unitId -> unitId.eq(value))}. */
    public PurchaseOrderCriteria withUnitId(Consumer<ComparableCriterion<PurchaseOrderCriteria, Long>> condition) {
        condition.accept(unitId);
        return this;
    }

    private final ComparableCriterion<PurchaseOrderCriteria, PurchaseOrderStatus> status = new ComparableCriterion<>(
            this, "status");

    public ComparableCriterion<PurchaseOrderCriteria, PurchaseOrderStatus> status() {
        return status;
    }

    public boolean hasStatus() {
        return status.isSet();
    }

    /** Shortcut for {@code status().eq(value)}; {@code null} does not filter. */
    public PurchaseOrderCriteria withStatus(PurchaseOrderStatus value) {
        return value == null ? this : status().eq(value);
    }

    /** A condition on {@code status}, the fluent way: {@code withStatus(status -> status.eq(value))}. */
    public PurchaseOrderCriteria withStatus(
            Consumer<ComparableCriterion<PurchaseOrderCriteria, PurchaseOrderStatus>> condition) {
        condition.accept(status);
        return this;
    }

    private final ComparableCriterion<PurchaseOrderCriteria, LocalDateTime> createdAt = new ComparableCriterion<>(this,
            "createdAt");

    public ComparableCriterion<PurchaseOrderCriteria, LocalDateTime> createdAt() {
        return createdAt;
    }

    public boolean hasCreatedAt() {
        return createdAt.isSet();
    }

    /** Shortcut for {@code createdAt().eq(value)}; {@code null} does not filter. */
    public PurchaseOrderCriteria withCreatedAt(LocalDateTime value) {
        return value == null ? this : createdAt().eq(value);
    }

    /** A condition on {@code createdAt}, the fluent way: {@code withCreatedAt(createdAt -> createdAt.eq(value))}. */
    public PurchaseOrderCriteria withCreatedAt(
            Consumer<ComparableCriterion<PurchaseOrderCriteria, LocalDateTime>> condition) {
        condition.accept(createdAt);
        return this;
    }

    @Override
    public List<Criterion<?, ?>> criterions() {
        return List.of(orderId, supplierId, unitId, status, createdAt);
    }

    // :: Alternative groups

    private List<PurchaseOrderCriteria> anyOf = List.of();

    @Override
    public List<PurchaseOrderCriteria> anyOf() {
        return anyOf;
    }

    public boolean hasAnyOf() {
        return !anyOf.isEmpty();
    }

    /** The alternative groups (see {@link Criteria#anyOf()}); replaces the previous ones. */
    public PurchaseOrderCriteria withAnyOf(List<PurchaseOrderCriteria> groups) {
        this.anyOf = groups == null ? List.of() : Collections.unmodifiableList(new ArrayList<>(groups));
        return this;
    }

    /** The alternative groups (see {@link Criteria#anyOf()}); replaces the previous ones. */
    public PurchaseOrderCriteria withAnyOf(PurchaseOrderCriteria... groups) {
        return withAnyOf(Arrays.asList(groups));
    }

    // :: Order By

    private OrderBy orderBy;

    public OrderBy orderBy() {
        return orderBy;
    }

    public PurchaseOrderCriteria withOrderBy(OrderBy orderBy) {
        this.orderBy = orderBy;
        return this;
    }

    /** Provisioned orderings: each one a complete ordering, the tie broken by the key. */
    public enum OrderBy {
        /** The most recent first (a supplier's orders). */
        MOST_RECENT_FIRST,
    }
}
