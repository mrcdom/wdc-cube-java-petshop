package br.com.wdc.petshop.domain.product;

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
import br.com.wdc.petshop.domain.ContainsAllCriterion;
import br.com.wdc.petshop.domain.WordsCriterion;
import br.com.wdc.petshop.domain.stocklevel.StockStatus;

/**
 * The products' criteria. The stock ones ({@code stockStatus}, {@code alert}, the ordering by {@code STOCK}) read the
 * levels of the ambient's stock unit ({@code PetshopAmbient.stockUnitId}; none: every unit).
 */
public class ProductCriteria implements Criteria {

    // :: Projection

    private Product projection;

    public Product projection() {
        return projection;
    }

    public ProductCriteria withProjection(Product projection) {
        this.projection = projection;
        return this;
    }

    // :: Criteria

    private final ComparableCriterion<ProductCriteria, Long> productId = new ComparableCriterion<>(this, "productId");

    public ComparableCriterion<ProductCriteria, Long> productId() {
        return productId;
    }

    public boolean hasProductId() {
        return productId.isSet();
    }

    /** Shortcut for {@code productId().eq(value)}; {@code null} does not filter. */
    public ProductCriteria withProductId(Long value) {
        return value == null ? this : productId().eq(value);
    }

    /** A condition on {@code productId}, the fluent way: {@code withProductId(productId -> productId.eq(value))}. */
    public ProductCriteria withProductId(Consumer<ComparableCriterion<ProductCriteria, Long>> condition) {
        condition.accept(productId);
        return this;
    }

    private final ComparableCriterion<ProductCriteria, Long> categoryId = new ComparableCriterion<>(this, "categoryId");

    public ComparableCriterion<ProductCriteria, Long> categoryId() {
        return categoryId;
    }

    public boolean hasCategoryId() {
        return categoryId.isSet();
    }

    /** Shortcut for {@code categoryId().eq(value)}; {@code null} does not filter. */
    public ProductCriteria withCategoryId(Long value) {
        return value == null ? this : categoryId().eq(value);
    }

    /**
     * A condition on {@code categoryId}, the fluent way: {@code withCategoryId(categoryId -> categoryId.eq(value))}.
     */
    public ProductCriteria withCategoryId(Consumer<ComparableCriterion<ProductCriteria, Long>> condition) {
        condition.accept(categoryId);
        return this;
    }

    private final ComparableCriterion<ProductCriteria, Long> supplierId = new ComparableCriterion<>(this, "supplierId");

    public ComparableCriterion<ProductCriteria, Long> supplierId() {
        return supplierId;
    }

    public boolean hasSupplierId() {
        return supplierId.isSet();
    }

    /** Shortcut for {@code supplierId().eq(value)}; {@code null} does not filter. */
    public ProductCriteria withSupplierId(Long value) {
        return value == null ? this : supplierId().eq(value);
    }

    /**
     * A condition on {@code supplierId}, the fluent way: {@code withSupplierId(supplierId -> supplierId.eq(value))}.
     */
    public ProductCriteria withSupplierId(Consumer<ComparableCriterion<ProductCriteria, Long>> condition) {
        condition.accept(supplierId);
        return this;
    }

    private final TextCriterion<ProductCriteria> sku = new TextCriterion<>(this, "sku");

    public TextCriterion<ProductCriteria> sku() {
        return sku;
    }

    public boolean hasSku() {
        return sku.isSet();
    }

    /** Shortcut for {@code sku().eq(value)}; {@code null} does not filter. */
    public ProductCriteria withSku(String value) {
        return value == null ? this : sku().eq(value);
    }

    /** A condition on {@code sku}, the fluent way: {@code withSku(sku -> sku.eq(value))}. */
    public ProductCriteria withSku(Consumer<TextCriterion<ProductCriteria>> condition) {
        condition.accept(sku);
        return this;
    }

    private final TextCriterion<ProductCriteria> ean = new TextCriterion<>(this, "ean");

    public TextCriterion<ProductCriteria> ean() {
        return ean;
    }

    public boolean hasEan() {
        return ean.isSet();
    }

    /** Shortcut for {@code ean().eq(value)}; {@code null} does not filter. */
    public ProductCriteria withEan(String value) {
        return value == null ? this : ean().eq(value);
    }

    /** A condition on {@code ean}, the fluent way: {@code withEan(ean -> ean.eq(value))}. */
    public ProductCriteria withEan(Consumer<TextCriterion<ProductCriteria>> condition) {
        condition.accept(ean);
        return this;
    }

    /** In the ambient's language. */
    private final TextCriterion<ProductCriteria> name = new TextCriterion<>(this, "name");

    public TextCriterion<ProductCriteria> name() {
        return name;
    }

    public boolean hasName() {
        return name.isSet();
    }

    /** Shortcut for {@code name().eq(value)}; {@code null} does not filter. */
    public ProductCriteria withName(String value) {
        return value == null ? this : name().eq(value);
    }

    /** A condition on {@code name}, the fluent way: {@code withName(name -> name.eq(value))}. */
    public ProductCriteria withName(Consumer<TextCriterion<ProductCriteria>> condition) {
        condition.accept(name);
        return this;
    }

    private final ComparableCriterion<ProductCriteria, Boolean> active = new ComparableCriterion<>(this, "active");

    public ComparableCriterion<ProductCriteria, Boolean> active() {
        return active;
    }

    public boolean hasActive() {
        return active.isSet();
    }

    /** Shortcut for {@code active().eq(value)}; {@code null} does not filter. */
    public ProductCriteria withActive(Boolean value) {
        return value == null ? this : active().eq(value);
    }

    /** A condition on {@code active}, the fluent way: {@code withActive(active -> active.eq(value))}. */
    public ProductCriteria withActive(Consumer<ComparableCriterion<ProductCriteria, Boolean>> condition) {
        condition.accept(active);
        return this;
    }

    /** In cents. */
    private final ComparableCriterion<ProductCriteria, Integer> price = new ComparableCriterion<>(this, "price");

    public ComparableCriterion<ProductCriteria, Integer> price() {
        return price;
    }

    public boolean hasPrice() {
        return price.isSet();
    }

    /** Shortcut for {@code price().eq(value)}; {@code null} does not filter. */
    public ProductCriteria withPrice(Integer value) {
        return value == null ? this : price().eq(value);
    }

    /** A condition on {@code price}, the fluent way: {@code withPrice(price -> price.eq(value))}. */
    public ProductCriteria withPrice(Consumer<ComparableCriterion<ProductCriteria, Integer>> condition) {
        condition.accept(price);
        return this;
    }

    /**
     * Every word in the name (in the ambient's language), the SKU, the EAN or the category's name (likewise), accents
     * and case aside.
     */
    private final WordsCriterion<ProductCriteria> search = new WordsCriterion<>(this, "search");

    public WordsCriterion<ProductCriteria> search() {
        return search;
    }

    public boolean hasSearch() {
        return search.isSet();
    }

    /** Shortcut for {@code search().words(text)}: every word of the text. */
    public ProductCriteria withSearch(String text) {
        return search().words(text);
    }

    /** A condition on {@code search}, the fluent way: {@code withSearch(search -> search.eq(value))}. */
    public ProductCriteria withSearch(Consumer<WordsCriterion<ProductCriteria>> condition) {
        condition.accept(search);
        return this;
    }

    /** Derived: the stock's status, over the sums. */
    private final ComparableCriterion<ProductCriteria, StockStatus> stockStatus = new ComparableCriterion<>(this,
            "stockStatus");

    public ComparableCriterion<ProductCriteria, StockStatus> stockStatus() {
        return stockStatus;
    }

    public boolean hasStockStatus() {
        return stockStatus.isSet();
    }

    /** Shortcut for {@code stockStatus().eq(value)}; {@code null} does not filter. */
    public ProductCriteria withStockStatus(StockStatus value) {
        return value == null ? this : stockStatus().eq(value);
    }

    /**
     * A condition on {@code stockStatus}, the fluent way:
     * {@code withStockStatus(stockStatus -> stockStatus.eq(value))}.
     */
    public ProductCriteria withStockStatus(Consumer<ComparableCriterion<ProductCriteria, StockStatus>> condition) {
        condition.accept(stockStatus);
        return this;
    }

    /** Derived: out of stock, or below the minimum (the status is not {@code OK}). */
    private final ComparableCriterion<ProductCriteria, Boolean> alert = new ComparableCriterion<>(this, "alert");

    public ComparableCriterion<ProductCriteria, Boolean> alert() {
        return alert;
    }

    public boolean hasAlert() {
        return alert.isSet();
    }

    /** Shortcut for {@code alert().eq(value)}; {@code null} does not filter. */
    public ProductCriteria withAlert(Boolean value) {
        return value == null ? this : alert().eq(value);
    }

    /** A condition on {@code alert}, the fluent way: {@code withAlert(alert -> alert.eq(value))}. */
    public ProductCriteria withAlert(Consumer<ComparableCriterion<ProductCriteria, Boolean>> condition) {
        condition.accept(alert);
        return this;
    }

    /** The tags the product has: {@code all(tags)}, every one of them. */
    private final ContainsAllCriterion<ProductCriteria, String> tags = new ContainsAllCriterion<>(this, "tags");

    public ContainsAllCriterion<ProductCriteria, String> tags() {
        return tags;
    }

    public boolean hasTags() {
        return tags.isSet();
    }

    /** A condition on {@code tags}, the fluent way: {@code withTags(tags -> tags.eq(value))}. */
    public ProductCriteria withTags(Consumer<ContainsAllCriterion<ProductCriteria, String>> condition) {
        condition.accept(tags);
        return this;
    }

    @Override
    public List<Criterion<?, ?>> criterions() {
        return List.of(productId, categoryId, supplierId, sku, ean, name, active, price, tags, search, stockStatus,
                alert);
    }

    // :: Alternative groups

    private List<ProductCriteria> anyOf = List.of();

    @Override
    public List<ProductCriteria> anyOf() {
        return anyOf;
    }

    public boolean hasAnyOf() {
        return !anyOf.isEmpty();
    }

    /** The alternative groups (see {@link Criteria#anyOf()}); replaces the previous ones. */
    public ProductCriteria withAnyOf(List<ProductCriteria> groups) {
        this.anyOf = groups == null ? List.of() : Collections.unmodifiableList(new ArrayList<>(groups));
        return this;
    }

    /** The alternative groups (see {@link Criteria#anyOf()}); replaces the previous ones. */
    public ProductCriteria withAnyOf(ProductCriteria... groups) {
        return withAnyOf(Arrays.asList(groups));
    }

    // :: Order By

    /**
     * The fields the products sort by.
     */
    public enum Field {
        ID,
        SKU,
        /** The name in the ambient's language, in its order; an empty one last. */
        NAME,
        /** The category's name in the ambient's language, in its order. */
        CATEGORY_NAME,
        /** The supplier's name, in the ambient's order. */
        SUPPLIER_NAME,
        PRICE,
        COST,
        /** The sum of the levels (of the ambient's stock unit). */
        STOCK,
        ACTIVE
    }

    private List<SortTerm<Field>> orderBy = List.of();

    /** The terms the rows come in, the tie broken by the key; none: by key. */
    public List<SortTerm<Field>> orderBy() {
        return orderBy;
    }

    @SafeVarargs
    public final ProductCriteria withOrderBy(SortTerm<Field>... terms) {
        this.orderBy = List.of(terms);
        return this;
    }

    public ProductCriteria withOrderBy(List<SortTerm<Field>> terms) {
        this.orderBy = terms == null ? List.of() : List.copyOf(terms);
        return this;
    }
}
