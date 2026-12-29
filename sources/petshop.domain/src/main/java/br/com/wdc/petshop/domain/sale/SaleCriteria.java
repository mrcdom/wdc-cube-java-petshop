package br.com.wdc.petshop.domain.sale;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

import br.com.wdc.framework.commons.lang.SortTerm;
import br.com.wdc.framework.domain.criteria.ComparableCriterion;
import br.com.wdc.framework.domain.criteria.Criteria;
import br.com.wdc.framework.domain.criteria.Criterion;
import br.com.wdc.petshop.domain.WordsCriterion;

/** The sales' criteria. */
public class SaleCriteria implements Criteria {

    // :: Projection

    private Sale projection;

    public Sale projection() {
        return projection;
    }

    public SaleCriteria withProjection(Sale projection) {
        this.projection = projection;
        return this;
    }

    // :: Criteria

    private final ComparableCriterion<SaleCriteria, Long> saleId = new ComparableCriterion<>(this, "saleId");

    public ComparableCriterion<SaleCriteria, Long> saleId() {
        return saleId;
    }

    public boolean hasSaleId() {
        return saleId.isSet();
    }

    /** Shortcut for {@code saleId().eq(value)}; {@code null} does not filter. */
    public SaleCriteria withSaleId(Long value) {
        return value == null ? this : saleId().eq(value);
    }

    /** A condition on {@code saleId}, the fluent way: {@code withSaleId(saleId -> saleId.eq(value))}. */
    public SaleCriteria withSaleId(Consumer<ComparableCriterion<SaleCriteria, Long>> condition) {
        condition.accept(saleId);
        return this;
    }

    private final ComparableCriterion<SaleCriteria, Long> unitId = new ComparableCriterion<>(this, "unitId");

    public ComparableCriterion<SaleCriteria, Long> unitId() {
        return unitId;
    }

    public boolean hasUnitId() {
        return unitId.isSet();
    }

    /** Shortcut for {@code unitId().eq(value)}; {@code null} does not filter. */
    public SaleCriteria withUnitId(Long value) {
        return value == null ? this : unitId().eq(value);
    }

    /** A condition on {@code unitId}, the fluent way: {@code withUnitId(unitId -> unitId.eq(value))}. */
    public SaleCriteria withUnitId(Consumer<ComparableCriterion<SaleCriteria, Long>> condition) {
        condition.accept(unitId);
        return this;
    }

    private final ComparableCriterion<SaleCriteria, Long> cashId = new ComparableCriterion<>(this, "cashId");

    public ComparableCriterion<SaleCriteria, Long> cashId() {
        return cashId;
    }

    public boolean hasCashId() {
        return cashId.isSet();
    }

    /** Shortcut for {@code cashId().eq(value)}; {@code null} does not filter. */
    public SaleCriteria withCashId(Long value) {
        return value == null ? this : cashId().eq(value);
    }

    /** A condition on {@code cashId}, the fluent way: {@code withCashId(cashId -> cashId.eq(value))}. */
    public SaleCriteria withCashId(Consumer<ComparableCriterion<SaleCriteria, Long>> condition) {
        condition.accept(cashId);
        return this;
    }

    private final ComparableCriterion<SaleCriteria, Long> sellerId = new ComparableCriterion<>(this, "sellerId");

    public ComparableCriterion<SaleCriteria, Long> sellerId() {
        return sellerId;
    }

    public boolean hasSellerId() {
        return sellerId.isSet();
    }

    /** Shortcut for {@code sellerId().eq(value)}; {@code null} does not filter. */
    public SaleCriteria withSellerId(Long value) {
        return value == null ? this : sellerId().eq(value);
    }

    /** A condition on {@code sellerId}, the fluent way: {@code withSellerId(sellerId -> sellerId.eq(value))}. */
    public SaleCriteria withSellerId(Consumer<ComparableCriterion<SaleCriteria, Long>> condition) {
        condition.accept(sellerId);
        return this;
    }

    private final ComparableCriterion<SaleCriteria, Long> customerId = new ComparableCriterion<>(this, "customerId");

    public ComparableCriterion<SaleCriteria, Long> customerId() {
        return customerId;
    }

    public boolean hasCustomerId() {
        return customerId.isSet();
    }

    /** Shortcut for {@code customerId().eq(value)}; {@code null} does not filter. */
    public SaleCriteria withCustomerId(Long value) {
        return value == null ? this : customerId().eq(value);
    }

    /**
     * A condition on {@code customerId}, the fluent way: {@code withCustomerId(customerId -> customerId.eq(value))}.
     */
    public SaleCriteria withCustomerId(Consumer<ComparableCriterion<SaleCriteria, Long>> condition) {
        condition.accept(customerId);
        return this;
    }

    private final ComparableCriterion<SaleCriteria, SaleStatus> status = new ComparableCriterion<>(this, "status");

    public ComparableCriterion<SaleCriteria, SaleStatus> status() {
        return status;
    }

    public boolean hasStatus() {
        return status.isSet();
    }

    /** Shortcut for {@code status().eq(value)}; {@code null} does not filter. */
    public SaleCriteria withStatus(SaleStatus value) {
        return value == null ? this : status().eq(value);
    }

    /** A condition on {@code status}, the fluent way: {@code withStatus(status -> status.eq(value))}. */
    public SaleCriteria withStatus(Consumer<ComparableCriterion<SaleCriteria, SaleStatus>> condition) {
        condition.accept(status);
        return this;
    }

    private final ComparableCriterion<SaleCriteria, LocalDateTime> at = new ComparableCriterion<>(this, "at");

    public ComparableCriterion<SaleCriteria, LocalDateTime> at() {
        return at;
    }

    public boolean hasAt() {
        return at.isSet();
    }

    /** Shortcut for {@code at().eq(value)}; {@code null} does not filter. */
    public SaleCriteria withAt(LocalDateTime value) {
        return value == null ? this : at().eq(value);
    }

    /** A condition on {@code at}, the fluent way: {@code withAt(at -> at.eq(value))}. */
    public SaleCriteria withAt(Consumer<ComparableCriterion<SaleCriteria, LocalDateTime>> condition) {
        condition.accept(at);
        return this;
    }

    /** The sales with an item of the product. */
    private final ComparableCriterion<SaleCriteria, Long> productId = new ComparableCriterion<>(this, "productId");

    public ComparableCriterion<SaleCriteria, Long> productId() {
        return productId;
    }

    public boolean hasProductId() {
        return productId.isSet();
    }

    /** Shortcut for {@code productId().eq(value)}; {@code null} does not filter. */
    public SaleCriteria withProductId(Long value) {
        return value == null ? this : productId().eq(value);
    }

    /** A condition on {@code productId}, the fluent way: {@code withProductId(productId -> productId.eq(value))}. */
    public SaleCriteria withProductId(Consumer<ComparableCriterion<SaleCriteria, Long>> condition) {
        condition.accept(productId);
        return this;
    }

    /** The sales with a payment of the method. */
    private final ComparableCriterion<SaleCriteria, PaymentMethod> paymentMethod = new ComparableCriterion<>(this,
            "paymentMethod");

    public ComparableCriterion<SaleCriteria, PaymentMethod> paymentMethod() {
        return paymentMethod;
    }

    public boolean hasPaymentMethod() {
        return paymentMethod.isSet();
    }

    /** Shortcut for {@code paymentMethod().eq(value)}; {@code null} does not filter. */
    public SaleCriteria withPaymentMethod(PaymentMethod value) {
        return value == null ? this : paymentMethod().eq(value);
    }

    /**
     * A condition on {@code paymentMethod}, the fluent way:
     * {@code withPaymentMethod(paymentMethod -> paymentMethod.eq(value))}.
     */
    public SaleCriteria withPaymentMethod(Consumer<ComparableCriterion<SaleCriteria, PaymentMethod>> condition) {
        condition.accept(paymentMethod);
        return this;
    }

    /** Every word in the sale's number, the customer's name or the seller's name, accents and case aside. */
    private final WordsCriterion<SaleCriteria> search = new WordsCriterion<>(this, "search");

    public WordsCriterion<SaleCriteria> search() {
        return search;
    }

    public boolean hasSearch() {
        return search.isSet();
    }

    /** Shortcut for {@code search().words(text)}: every word of the text. */
    public SaleCriteria withSearch(String text) {
        return search().words(text);
    }

    /** A condition on {@code search}, the fluent way: {@code withSearch(search -> search.eq(value))}. */
    public SaleCriteria withSearch(Consumer<WordsCriterion<SaleCriteria>> condition) {
        condition.accept(search);
        return this;
    }

    @Override
    public List<Criterion<?, ?>> criterions() {
        return List.of(saleId, unitId, cashId, sellerId, customerId, status, at, productId, paymentMethod, search);
    }

    // :: Alternative groups

    private List<SaleCriteria> anyOf = List.of();

    @Override
    public List<SaleCriteria> anyOf() {
        return anyOf;
    }

    public boolean hasAnyOf() {
        return !anyOf.isEmpty();
    }

    /** The alternative groups (see {@link Criteria#anyOf()}); replaces the previous ones. */
    public SaleCriteria withAnyOf(List<SaleCriteria> groups) {
        this.anyOf = groups == null ? List.of() : Collections.unmodifiableList(new ArrayList<>(groups));
        return this;
    }

    /** The alternative groups (see {@link Criteria#anyOf()}); replaces the previous ones. */
    public SaleCriteria withAnyOf(SaleCriteria... groups) {
        return withAnyOf(Arrays.asList(groups));
    }

    // :: Order By

    private OrderBy orderBy;

    public OrderBy orderBy() {
        return orderBy;
    }

    public SaleCriteria withOrderBy(OrderBy orderBy) {
        this.orderBy = orderBy;
        return this;
    }

    /** Provisioned orderings: each one a complete ordering, the tie broken by the key. */
    public enum OrderBy {
        /** The most recent first (a customer's history). */
        MOST_RECENT_FIRST,
    }

    // :: Sort

    /** What the sales order by. */
    public enum Field {
        ID,
        /** When it was made. */
        AT,
        TOTAL,
        /** The seller's name, in the ambient language's order. */
        SELLER_NAME,
        /** The customer's name, in the ambient language's order; none last. */
        CUSTOMER_NAME,
        /** The unit's name, in the ambient language's order. */
        UNIT_NAME,
        /** The sum of the items' quantities. */
        ITEM_COUNT,
        /** The status, by its name. */
        STATUS
    }

    private List<SortTerm<Field>> sortBy = List.of();

    /** The terms the rows come in, the tie broken by the key; none: by key. */
    public List<SortTerm<Field>> sortBy() {
        return sortBy;
    }

    @SafeVarargs
    public final SaleCriteria withSortBy(SortTerm<Field>... terms) {
        this.sortBy = List.of(terms);
        return this;
    }

    public SaleCriteria withSortBy(List<SortTerm<Field>> terms) {
        this.sortBy = terms == null ? List.of() : List.copyOf(terms);
        return this;
    }
}
