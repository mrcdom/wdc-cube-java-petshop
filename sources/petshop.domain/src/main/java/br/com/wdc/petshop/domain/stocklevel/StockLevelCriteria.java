package br.com.wdc.petshop.domain.stocklevel;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

import br.com.wdc.framework.commons.lang.SortTerm;
import br.com.wdc.framework.domain.criteria.ComparableCriterion;
import br.com.wdc.framework.domain.criteria.Criteria;
import br.com.wdc.framework.domain.criteria.Criterion;
import br.com.wdc.framework.domain.criteria.TextCriterion;

/**
 * The stock levels' criteria. Without ordering, by product, then unit; the order asked, its ties by product, then unit.
 */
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

    private final ComparableCriterion<StockLevelCriteria, Long> productId = new ComparableCriterion<>(this,
            "productId");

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

    /** A condition on {@code productId}, the fluent way: {@code withProductId(productId -> productId.eq(value))}. */
    public StockLevelCriteria withProductId(Consumer<ComparableCriterion<StockLevelCriteria, Long>> condition) {
        return Criteria.with(this, productId, condition);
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

    /** A condition on {@code unitId}, the fluent way: {@code withUnitId(unitId -> unitId.eq(value))}. */
    public StockLevelCriteria withUnitId(Consumer<ComparableCriterion<StockLevelCriteria, Long>> condition) {
        return Criteria.with(this, unitId, condition);
    }

    private final ComparableCriterion<StockLevelCriteria, Integer> quantity = new ComparableCriterion<>(this,
            "quantity");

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

    /** A condition on {@code quantity}, the fluent way: {@code withQuantity(quantity -> quantity.eq(value))}. */
    public StockLevelCriteria withQuantity(Consumer<ComparableCriterion<StockLevelCriteria, Integer>> condition) {
        return Criteria.with(this, quantity, condition);
    }

    /** A level without one matches only {@code isNull}. */
    private final ComparableCriterion<StockLevelCriteria, LocalDate> expires = new ComparableCriterion<>(this,
            "expires");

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

    /** A condition on {@code expires}, the fluent way: {@code withExpires(expires -> expires.eq(value))}. */
    public StockLevelCriteria withExpires(Consumer<ComparableCriterion<StockLevelCriteria, LocalDate>> condition) {
        return Criteria.with(this, expires, condition);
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

    /** A condition on {@code alert}, the fluent way: {@code withAlert(alert -> alert.eq(value))}. */
    public StockLevelCriteria withAlert(Consumer<ComparableCriterion<StockLevelCriteria, Boolean>> condition) {
        return Criteria.with(this, alert, condition);
    }

    /** The product's category: {@code in} its descendants' too, as the caller expands them. */
    private final ComparableCriterion<StockLevelCriteria, Long> categoryId = new ComparableCriterion<>(this,
            "categoryId");

    public ComparableCriterion<StockLevelCriteria, Long> categoryId() {
        return categoryId;
    }

    public boolean hasCategoryId() {
        return categoryId.isSet();
    }

    /**
     * A condition on {@code categoryId}, the fluent way: {@code withCategoryId(categoryId -> categoryId.eq(value))}.
     */
    public StockLevelCriteria withCategoryId(Consumer<ComparableCriterion<StockLevelCriteria, Long>> condition) {
        return Criteria.with(this, categoryId, condition);
    }

    /**
     * The words looked for ({@code matchingWords}): each starts some word of the product's SKU, its name and its
     * category's (in the ambient's language), or its supplier's name, accents and case aside.
     */
    private final TextCriterion<StockLevelCriteria> search = new TextCriterion<>(this, "search");

    public TextCriterion<StockLevelCriteria> search() {
        return search;
    }

    public boolean hasSearch() {
        return search.isSet();
    }

    /** Shortcut for {@code search().matchingWords(text)}; no word does not filter. */
    public StockLevelCriteria withSearch(String text) {
        return search().matchingWords(text);
    }

    /** A condition on {@code search}, the fluent way: {@code withSearch(search -> search.eq(value))}. */
    public StockLevelCriteria withSearch(Consumer<TextCriterion<StockLevelCriteria>> condition) {
        return Criteria.with(this, search, condition);
    }

    @Override
    public List<Criterion<?, ?>> criterions() {
        return List.of(productId, unitId, quantity, expires, alert, categoryId, search);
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

    // :: Order By

    /** The fields the levels sort by. */
    public enum Field {
        /** The product's SKU, case aside. */
        SKU,
        /** The product's name in the ambient's language, in its order; an empty one last. */
        PRODUCT_NAME,
        /** The category's name in the ambient's language, in its order; none last. */
        CATEGORY_NAME,
        /** The supplier's name, in the ambient's order; none last. */
        SUPPLIER_NAME,
        QUANTITY,
        MINIMUM,
        /** Derived: what is missing to the minimum, never below 0. */
        SHORTAGE,
        /** Derived: the status, the most severe last (OK, low, out of stock). */
        STATUS,
        /** The product's unit cost. */
        COST,
        /** Derived: the positive quantity times the cost. */
        VALUE,
        /** The batch, in the ambient's order; an empty one last. */
        BATCH,
        /** When it expires; the never expiring last going up, first going down. */
        EXPIRES
    }

    private List<SortTerm<Field>> orderBy = List.of();

    /** The terms the rows come in, the tie broken by product, then unit; none: by product, then unit. */
    public List<SortTerm<Field>> orderBy() {
        return orderBy;
    }

    @SafeVarargs
    public final StockLevelCriteria withOrderBy(SortTerm<Field>... terms) {
        this.orderBy = List.of(terms);
        return this;
    }

    public StockLevelCriteria withOrderBy(List<SortTerm<Field>> terms) {
        this.orderBy = terms == null ? List.of() : List.copyOf(terms);
        return this;
    }
}
