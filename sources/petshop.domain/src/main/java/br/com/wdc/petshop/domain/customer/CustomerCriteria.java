package br.com.wdc.petshop.domain.customer;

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
import br.com.wdc.framework.domain.criteria.TextCriterion;
import br.com.wdc.petshop.domain.WordsCriterion;

/** The customers' criteria. */
public class CustomerCriteria implements Criteria {

    // :: Projection

    private Customer projection;

    public Customer projection() {
        return projection;
    }

    public CustomerCriteria withProjection(Customer projection) {
        this.projection = projection;
        return this;
    }

    // :: Criteria

    private final ComparableCriterion<CustomerCriteria, Long> customerId = new ComparableCriterion<>(this,
            "customerId");

    public ComparableCriterion<CustomerCriteria, Long> customerId() {
        return customerId;
    }

    public boolean hasCustomerId() {
        return customerId.isSet();
    }

    /** Shortcut for {@code customerId().eq(value)}; {@code null} does not filter. */
    public CustomerCriteria withCustomerId(Long value) {
        return value == null ? this : customerId().eq(value);
    }

    /**
     * A condition on {@code customerId}, the fluent way: {@code withCustomerId(customerId -> customerId.eq(value))}.
     */
    public CustomerCriteria withCustomerId(Consumer<ComparableCriterion<CustomerCriteria, Long>> condition) {
        condition.accept(customerId);
        return this;
    }

    private final ComparableCriterion<CustomerCriteria, Long> unitId = new ComparableCriterion<>(this, "unitId");

    public ComparableCriterion<CustomerCriteria, Long> unitId() {
        return unitId;
    }

    public boolean hasUnitId() {
        return unitId.isSet();
    }

    /** Shortcut for {@code unitId().eq(value)}; {@code null} does not filter. */
    public CustomerCriteria withUnitId(Long value) {
        return value == null ? this : unitId().eq(value);
    }

    /** A condition on {@code unitId}, the fluent way: {@code withUnitId(unitId -> unitId.eq(value))}. */
    public CustomerCriteria withUnitId(Consumer<ComparableCriterion<CustomerCriteria, Long>> condition) {
        condition.accept(unitId);
        return this;
    }

    private final TextCriterion<CustomerCriteria> cpf = new TextCriterion<>(this, "cpf");

    public TextCriterion<CustomerCriteria> cpf() {
        return cpf;
    }

    public boolean hasCpf() {
        return cpf.isSet();
    }

    /** Shortcut for {@code cpf().eq(value)}; {@code null} does not filter. */
    public CustomerCriteria withCpf(String value) {
        return value == null ? this : cpf().eq(value);
    }

    /** A condition on {@code cpf}, the fluent way: {@code withCpf(cpf -> cpf.eq(value))}. */
    public CustomerCriteria withCpf(Consumer<TextCriterion<CustomerCriteria>> condition) {
        condition.accept(cpf);
        return this;
    }

    private final TextCriterion<CustomerCriteria> name = new TextCriterion<>(this, "name");

    public TextCriterion<CustomerCriteria> name() {
        return name;
    }

    public boolean hasName() {
        return name.isSet();
    }

    /** Shortcut for {@code name().eq(value)}; {@code null} does not filter. */
    public CustomerCriteria withName(String value) {
        return value == null ? this : name().eq(value);
    }

    /** A condition on {@code name}, the fluent way: {@code withName(name -> name.eq(value))}. */
    public CustomerCriteria withName(Consumer<TextCriterion<CustomerCriteria>> condition) {
        condition.accept(name);
        return this;
    }

    private final TextCriterion<CustomerCriteria> email = new TextCriterion<>(this, "email");

    public TextCriterion<CustomerCriteria> email() {
        return email;
    }

    public boolean hasEmail() {
        return email.isSet();
    }

    /** Shortcut for {@code email().eq(value)}; {@code null} does not filter. */
    public CustomerCriteria withEmail(String value) {
        return value == null ? this : email().eq(value);
    }

    /** A condition on {@code email}, the fluent way: {@code withEmail(email -> email.eq(value))}. */
    public CustomerCriteria withEmail(Consumer<TextCriterion<CustomerCriteria>> condition) {
        condition.accept(email);
        return this;
    }

    /** Who referred them, by key. */
    private final ComparableCriterion<CustomerCriteria, Long> referredBy = new ComparableCriterion<>(this,
            "referredBy");

    public ComparableCriterion<CustomerCriteria, Long> referredBy() {
        return referredBy;
    }

    public boolean hasReferredBy() {
        return referredBy.isSet();
    }

    /** Shortcut for {@code referredBy().eq(value)}; {@code null} does not filter. */
    public CustomerCriteria withReferredBy(Long value) {
        return value == null ? this : referredBy().eq(value);
    }

    /**
     * A condition on {@code referredBy}, the fluent way: {@code withReferredBy(referredBy -> referredBy.eq(value))}.
     */
    public CustomerCriteria withReferredBy(Consumer<ComparableCriterion<CustomerCriteria, Long>> condition) {
        condition.accept(referredBy);
        return this;
    }

    private final ComparableCriterion<CustomerCriteria, LocalDateTime> createdAt = new ComparableCriterion<>(this,
            "createdAt");

    public ComparableCriterion<CustomerCriteria, LocalDateTime> createdAt() {
        return createdAt;
    }

    public boolean hasCreatedAt() {
        return createdAt.isSet();
    }

    /** Shortcut for {@code createdAt().eq(value)}; {@code null} does not filter. */
    public CustomerCriteria withCreatedAt(LocalDateTime value) {
        return value == null ? this : createdAt().eq(value);
    }

    /** A condition on {@code createdAt}, the fluent way: {@code withCreatedAt(createdAt -> createdAt.eq(value))}. */
    public CustomerCriteria withCreatedAt(Consumer<ComparableCriterion<CustomerCriteria, LocalDateTime>> condition) {
        condition.accept(createdAt);
        return this;
    }

    private final ComparableCriterion<CustomerCriteria, Integer> balance = new ComparableCriterion<>(this, "balance");

    public ComparableCriterion<CustomerCriteria, Integer> balance() {
        return balance;
    }

    public boolean hasBalance() {
        return balance.isSet();
    }

    /** Shortcut for {@code balance().eq(value)}; {@code null} does not filter. */
    public CustomerCriteria withBalance(Integer value) {
        return value == null ? this : balance().eq(value);
    }

    /** A condition on {@code balance}, the fluent way: {@code withBalance(balance -> balance.eq(value))}. */
    public CustomerCriteria withBalance(Consumer<ComparableCriterion<CustomerCriteria, Integer>> condition) {
        condition.accept(balance);
        return this;
    }

    private final ComparableCriterion<CustomerCriteria, Boolean> marketing = new ComparableCriterion<>(this,
            "marketing");

    public ComparableCriterion<CustomerCriteria, Boolean> marketing() {
        return marketing;
    }

    public boolean hasMarketing() {
        return marketing.isSet();
    }

    /** Shortcut for {@code marketing().eq(value)}; {@code null} does not filter. */
    public CustomerCriteria withMarketing(Boolean value) {
        return value == null ? this : marketing().eq(value);
    }

    /** A condition on {@code marketing}, the fluent way: {@code withMarketing(marketing -> marketing.eq(value))}. */
    public CustomerCriteria withMarketing(Consumer<ComparableCriterion<CustomerCriteria, Boolean>> condition) {
        condition.accept(marketing);
        return this;
    }

    /** The situation on the ambient's day. */
    private final ComparableCriterion<CustomerCriteria, CustomerSituation> situation = new ComparableCriterion<>(this,
            "situation");

    public ComparableCriterion<CustomerCriteria, CustomerSituation> situation() {
        return situation;
    }

    public boolean hasSituation() {
        return situation.isSet();
    }

    /** Shortcut for {@code situation().eq(value)}; {@code null} does not filter. */
    public CustomerCriteria withSituation(CustomerSituation value) {
        return value == null ? this : situation().eq(value);
    }

    /** A condition on {@code situation}, the fluent way: {@code withSituation(situation -> situation.eq(value))}. */
    public CustomerCriteria withSituation(
            Consumer<ComparableCriterion<CustomerCriteria, CustomerSituation>> condition) {
        condition.accept(situation);
        return this;
    }

    /** Who has a pet of the species. */
    private final ComparableCriterion<CustomerCriteria, String> petSpeciesId = new ComparableCriterion<>(this,
            "petSpeciesId");

    public ComparableCriterion<CustomerCriteria, String> petSpeciesId() {
        return petSpeciesId;
    }

    public boolean hasPetSpeciesId() {
        return petSpeciesId.isSet();
    }

    /** Shortcut for {@code petSpeciesId().eq(value)}; {@code null} does not filter. */
    public CustomerCriteria withPetSpeciesId(String value) {
        return value == null ? this : petSpeciesId().eq(value);
    }

    /**
     * A condition on {@code petSpeciesId}, the fluent way:
     * {@code withPetSpeciesId(petSpeciesId -> petSpeciesId.eq(value))}.
     */
    public CustomerCriteria withPetSpeciesId(Consumer<ComparableCriterion<CustomerCriteria, String>> condition) {
        condition.accept(petSpeciesId);
        return this;
    }

    /** Every word in the name, the CPF, the e-mail or one of the phones, accents and case aside. */
    private final WordsCriterion<CustomerCriteria> search = new WordsCriterion<>(this, "search");

    public WordsCriterion<CustomerCriteria> search() {
        return search;
    }

    public boolean hasSearch() {
        return search.isSet();
    }

    /** Shortcut for {@code search().words(text)}: every word of the text. */
    public CustomerCriteria withSearch(String text) {
        return search().words(text);
    }

    /** A condition on {@code search}, the fluent way: {@code withSearch(search -> search.eq(value))}. */
    public CustomerCriteria withSearch(Consumer<WordsCriterion<CustomerCriteria>> condition) {
        condition.accept(search);
        return this;
    }

    @Override
    public List<Criterion<?, ?>> criterions() {
        return List.of(customerId, unitId, cpf, name, email, referredBy, createdAt, balance, marketing, situation,
                petSpeciesId, search);
    }

    // :: Alternative groups

    private List<CustomerCriteria> anyOf = List.of();

    @Override
    public List<CustomerCriteria> anyOf() {
        return anyOf;
    }

    public boolean hasAnyOf() {
        return !anyOf.isEmpty();
    }

    /** The alternative groups (see {@link Criteria#anyOf()}); replaces the previous ones. */
    public CustomerCriteria withAnyOf(List<CustomerCriteria> groups) {
        this.anyOf = groups == null ? List.of() : Collections.unmodifiableList(new ArrayList<>(groups));
        return this;
    }

    /** The alternative groups (see {@link Criteria#anyOf()}); replaces the previous ones. */
    public CustomerCriteria withAnyOf(CustomerCriteria... groups) {
        return withAnyOf(Arrays.asList(groups));
    }

    // :: Order By

    /**
     * What the customers order by: what compares the same in the database and in the service.
     */
    public enum Field {
        ID,
        /** The name, in the ambient language's order; an empty one last. */
        NAME,
        CPF,
        /** How many pets they have. */
        PET_COUNT,
        /** Their unit's name, in the ambient language's order. */
        UNIT_NAME,
        /** The situation on the ambient's day, by its name. */
        SITUATION,
        BALANCE,
        CREATED_AT
    }

    private List<SortTerm<Field>> orderBy = List.of();

    /** The terms the rows come in, the tie broken by the key; none: by key. */
    public List<SortTerm<Field>> orderBy() {
        return orderBy;
    }

    @SafeVarargs
    public final CustomerCriteria withOrderBy(SortTerm<Field>... terms) {
        this.orderBy = List.of(terms);
        return this;
    }

    public CustomerCriteria withOrderBy(List<SortTerm<Field>> terms) {
        this.orderBy = terms == null ? List.of() : List.copyOf(terms);
        return this;
    }
}
