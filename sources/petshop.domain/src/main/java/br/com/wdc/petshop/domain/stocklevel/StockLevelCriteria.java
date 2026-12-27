package br.com.wdc.petshop.domain.stocklevel;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import br.com.wdc.framework.domain.criteria.ComparableCriterion;
import br.com.wdc.framework.domain.criteria.Criteria;
import br.com.wdc.framework.domain.criteria.Criterion;

/** The stock levels' criteria. Without ordering, by product, then unit. */
public class StockLevelCriteria implements Criteria {

    // :: Projection

    private StockLevel projection;

    public StockLevel projection() {
        return projection;
    }

    public StockLevelCriteria withProjection(StockLevel projection) {
        this.projection = projection;
        return this;
    }

    // :: Criteria

    private final ComparableCriterion<StockLevelCriteria, Long> productId = new ComparableCriterion<>(this, "productId");

    public ComparableCriterion<StockLevelCriteria, Long> productId() {
        return productId;
    }

    public boolean hasProductId() {
        return productId.isSet();
    }

    /** Shortcut for {@code productId().eq(value)}; {@code null} does not filter. */
    public StockLevelCriteria withProductId(Long value) {
        return value == null ? this : productId().eq(value);
    }

    private final ComparableCriterion<StockLevelCriteria, Long> unitId = new ComparableCriterion<>(this, "unitId");

    public ComparableCriterion<StockLevelCriteria, Long> unitId() {
        return unitId;
    }

    public boolean hasUnitId() {
        return unitId.isSet();
    }

    /** Shortcut for {@code unitId().eq(value)}; {@code null} does not filter. */
    public StockLevelCriteria withUnitId(Long value) {
        return value == null ? this : unitId().eq(value);
    }

    private final ComparableCriterion<StockLevelCriteria, Integer> quantity = new ComparableCriterion<>(this, "quantity");

    public ComparableCriterion<StockLevelCriteria, Integer> quantity() {
        return quantity;
    }

    public boolean hasQuantity() {
        return quantity.isSet();
    }

    /** Shortcut for {@code quantity().eq(value)}; {@code null} does not filter. */
    public StockLevelCriteria withQuantity(Integer value) {
        return value == null ? this : quantity().eq(value);
    }

    /** A level without one matches only {@code isNull}. */
    private final ComparableCriterion<StockLevelCriteria, LocalDate> expires = new ComparableCriterion<>(this, "expires");

    public ComparableCriterion<StockLevelCriteria, LocalDate> expires() {
        return expires;
    }

    public boolean hasExpires() {
        return expires.isSet();
    }

    /** Shortcut for {@code expires().eq(value)}; {@code null} does not filter. */
    public StockLevelCriteria withExpires(LocalDate value) {
        return value == null ? this : expires().eq(value);
    }

    /** Derived: out of stock, or below its minimum. */
    private final ComparableCriterion<StockLevelCriteria, Boolean> alert = new ComparableCriterion<>(this, "alert");

    public ComparableCriterion<StockLevelCriteria, Boolean> alert() {
        return alert;
    }

    public boolean hasAlert() {
        return alert.isSet();
    }

    /** Shortcut for {@code alert().eq(value)}; {@code null} does not filter. */
    public StockLevelCriteria withAlert(Boolean value) {
        return value == null ? this : alert().eq(value);
    }

    @Override
    public List<Criterion<?, ?>> criterions() {
        return List.of(productId, unitId, quantity, expires, alert);
    }

    // :: Alternative groups

    private List<StockLevelCriteria> anyOf = List.of();

    @Override
    public List<StockLevelCriteria> anyOf() {
        return anyOf;
    }

    public boolean hasAnyOf() {
        return !anyOf.isEmpty();
    }

    /** The alternative groups (see {@link Criteria#anyOf()}); replaces the previous ones. */
    public StockLevelCriteria withAnyOf(List<StockLevelCriteria> groups) {
        this.anyOf = groups == null ? List.of() : Collections.unmodifiableList(new ArrayList<>(groups));
        return this;
    }

    /** The alternative groups (see {@link Criteria#anyOf()}); replaces the previous ones. */
    public StockLevelCriteria withAnyOf(StockLevelCriteria... groups) {
        return withAnyOf(Arrays.asList(groups));
    }
}
