package br.com.wdc.petshop.domain.customer;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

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

    private final ComparableCriterion<CustomerCriteria, Long> customerId = new ComparableCriterion<>(this, "customerId");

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

    /** Who referred them, by key. */
    private final ComparableCriterion<CustomerCriteria, Long> referredBy = new ComparableCriterion<>(this, "referredBy");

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

    private final ComparableCriterion<CustomerCriteria, LocalDateTime> createdAt = new ComparableCriterion<>(this, "createdAt");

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

    private final ComparableCriterion<CustomerCriteria, Boolean> marketing = new ComparableCriterion<>(this, "marketing");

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

    /** The situation on the ambient's day. */
    private final ComparableCriterion<CustomerCriteria, CustomerSituation> situation = new ComparableCriterion<>(this, "situation");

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

    /** Who has a pet of the species. */
    private final ComparableCriterion<CustomerCriteria, String> petSpeciesId = new ComparableCriterion<>(this, "petSpeciesId");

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
