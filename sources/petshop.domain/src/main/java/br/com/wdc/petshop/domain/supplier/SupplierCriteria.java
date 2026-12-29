package br.com.wdc.petshop.domain.supplier;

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
import br.com.wdc.petshop.domain.WordsCriterion;

/** The suppliers' criteria. Without ordering, by key. */
public class SupplierCriteria implements Criteria {

    // :: Projection

    private Supplier projection;

    public Supplier projection() {
        return projection;
    }

    public SupplierCriteria withProjection(Supplier projection) {
        this.projection = projection;
        return this;
    }

    // :: Criteria

    private final ComparableCriterion<SupplierCriteria, Long> supplierId = new ComparableCriterion<>(this,
            "supplierId");

    public ComparableCriterion<SupplierCriteria, Long> supplierId() {
        return supplierId;
    }

    public boolean hasSupplierId() {
        return supplierId.isSet();
    }

    /** Shortcut for {@code supplierId().eq(value)}; {@code null} does not filter. */
    public SupplierCriteria withSupplierId(Long value) {
        return value == null ? this : supplierId().eq(value);
    }

    /**
     * A condition on {@code supplierId}, the fluent way: {@code withSupplierId(supplierId -> supplierId.eq(value))}.
     */
    public SupplierCriteria withSupplierId(Consumer<ComparableCriterion<SupplierCriteria, Long>> condition) {
        condition.accept(supplierId);
        return this;
    }

    private final TextCriterion<SupplierCriteria> name = new TextCriterion<>(this, "name");

    public TextCriterion<SupplierCriteria> name() {
        return name;
    }

    public boolean hasName() {
        return name.isSet();
    }

    /** Shortcut for {@code name().eq(value)}; {@code null} does not filter. */
    public SupplierCriteria withName(String value) {
        return value == null ? this : name().eq(value);
    }

    /** A condition on {@code name}, the fluent way: {@code withName(name -> name.eq(value))}. */
    public SupplierCriteria withName(Consumer<TextCriterion<SupplierCriteria>> condition) {
        condition.accept(name);
        return this;
    }

    private final TextCriterion<SupplierCriteria> cnpj = new TextCriterion<>(this, "cnpj");

    public TextCriterion<SupplierCriteria> cnpj() {
        return cnpj;
    }

    public boolean hasCnpj() {
        return cnpj.isSet();
    }

    /** Shortcut for {@code cnpj().eq(value)}; {@code null} does not filter. */
    public SupplierCriteria withCnpj(String value) {
        return value == null ? this : cnpj().eq(value);
    }

    /** A condition on {@code cnpj}, the fluent way: {@code withCnpj(cnpj -> cnpj.eq(value))}. */
    public SupplierCriteria withCnpj(Consumer<TextCriterion<SupplierCriteria>> condition) {
        condition.accept(cnpj);
        return this;
    }

    /** Every word in the name, the CNPJ or a contact's name, accents and case aside. */
    private final WordsCriterion<SupplierCriteria> search = new WordsCriterion<>(this, "search");

    public WordsCriterion<SupplierCriteria> search() {
        return search;
    }

    public boolean hasSearch() {
        return search.isSet();
    }

    /** Shortcut for {@code search().words(text)}: every word of the text. */
    public SupplierCriteria withSearch(String text) {
        return search().words(text);
    }

    /** A condition on {@code search}, the fluent way: {@code withSearch(search -> search.eq(value))}. */
    public SupplierCriteria withSearch(Consumer<WordsCriterion<SupplierCriteria>> condition) {
        condition.accept(search);
        return this;
    }

    @Override
    public List<Criterion<?, ?>> criterions() {
        return List.of(supplierId, name, cnpj, search);
    }

    // :: Alternative groups

    private List<SupplierCriteria> anyOf = List.of();

    @Override
    public List<SupplierCriteria> anyOf() {
        return anyOf;
    }

    public boolean hasAnyOf() {
        return !anyOf.isEmpty();
    }

    /** The alternative groups (see {@link Criteria#anyOf()}); replaces the previous ones. */
    public SupplierCriteria withAnyOf(List<SupplierCriteria> groups) {
        this.anyOf = groups == null ? List.of() : Collections.unmodifiableList(new ArrayList<>(groups));
        return this;
    }

    /** The alternative groups (see {@link Criteria#anyOf()}); replaces the previous ones. */
    public SupplierCriteria withAnyOf(SupplierCriteria... groups) {
        return withAnyOf(Arrays.asList(groups));
    }

    // :: Sort

    /** What the suppliers order by. */
    public enum Field {
        ID,
        /** The name, in the ambient language's order. */
        NAME,
        CNPJ,
        LEAD_DAYS,
        /** How many products it supplies. */
        PRODUCT_COUNT,
        /** How many of its orders are not received. */
        OPEN_ORDERS
    }

    private List<SortTerm<Field>> orderBy = List.of();

    /** The terms the rows come in, the tie broken by the key; none: by key. */
    public List<SortTerm<Field>> orderBy() {
        return orderBy;
    }

    @SafeVarargs
    public final SupplierCriteria withOrderBy(SortTerm<Field>... terms) {
        this.orderBy = List.of(terms);
        return this;
    }

    public SupplierCriteria withOrderBy(List<SortTerm<Field>> terms) {
        this.orderBy = terms == null ? List.of() : List.copyOf(terms);
        return this;
    }
}
