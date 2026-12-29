package br.com.wdc.petshop.domain.pet;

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
import br.com.wdc.petshop.domain.AnimalSize;
import br.com.wdc.petshop.domain.WordsCriterion;

/** The pets' criteria; the order is the list's ({@link #withOrderBy}), by key when none is asked for. */
public class PetCriteria implements Criteria {

    // :: Projection

    private Pet projection;

    public Pet projection() {
        return projection;
    }

    public PetCriteria withProjection(Pet projection) {
        this.projection = projection;
        return this;
    }

    // :: Criteria

    private final ComparableCriterion<PetCriteria, Long> petId = new ComparableCriterion<>(this, "petId");

    public ComparableCriterion<PetCriteria, Long> petId() {
        return petId;
    }

    public boolean hasPetId() {
        return petId.isSet();
    }

    /** Shortcut for {@code petId().eq(value)}; {@code null} does not filter. */
    public PetCriteria withPetId(Long value) {
        return value == null ? this : petId().eq(value);
    }

    /** A condition on {@code petId}, the fluent way: {@code withPetId(petId -> petId.eq(value))}. */
    public PetCriteria withPetId(Consumer<ComparableCriterion<PetCriteria, Long>> condition) {
        return Criteria.with(this, petId, condition);
    }

    private final ComparableCriterion<PetCriteria, Long> customerId = new ComparableCriterion<>(this, "customerId");

    public ComparableCriterion<PetCriteria, Long> customerId() {
        return customerId;
    }

    public boolean hasCustomerId() {
        return customerId.isSet();
    }

    /** Shortcut for {@code customerId().eq(value)}; {@code null} does not filter. */
    public PetCriteria withCustomerId(Long value) {
        return value == null ? this : customerId().eq(value);
    }

    /**
     * A condition on {@code customerId}, the fluent way: {@code withCustomerId(customerId -> customerId.eq(value))}.
     */
    public PetCriteria withCustomerId(Consumer<ComparableCriterion<PetCriteria, Long>> condition) {
        return Criteria.with(this, customerId, condition);
    }

    private final ComparableCriterion<PetCriteria, String> speciesId = new ComparableCriterion<>(this, "speciesId");

    public ComparableCriterion<PetCriteria, String> speciesId() {
        return speciesId;
    }

    public boolean hasSpeciesId() {
        return speciesId.isSet();
    }

    /** Shortcut for {@code speciesId().eq(value)}; {@code null} does not filter. */
    public PetCriteria withSpeciesId(String value) {
        return value == null ? this : speciesId().eq(value);
    }

    /** A condition on {@code speciesId}, the fluent way: {@code withSpeciesId(speciesId -> speciesId.eq(value))}. */
    public PetCriteria withSpeciesId(Consumer<ComparableCriterion<PetCriteria, String>> condition) {
        return Criteria.with(this, speciesId, condition);
    }

    private final ComparableCriterion<PetCriteria, Long> breedId = new ComparableCriterion<>(this, "breedId");

    public ComparableCriterion<PetCriteria, Long> breedId() {
        return breedId;
    }

    public boolean hasBreedId() {
        return breedId.isSet();
    }

    /** Shortcut for {@code breedId().eq(value)}; {@code null} does not filter. */
    public PetCriteria withBreedId(Long value) {
        return value == null ? this : breedId().eq(value);
    }

    /** A condition on {@code breedId}, the fluent way: {@code withBreedId(breedId -> breedId.eq(value))}. */
    public PetCriteria withBreedId(Consumer<ComparableCriterion<PetCriteria, Long>> condition) {
        return Criteria.with(this, breedId, condition);
    }

    private final TextCriterion<PetCriteria> name = new TextCriterion<>(this, "name");

    public TextCriterion<PetCriteria> name() {
        return name;
    }

    public boolean hasName() {
        return name.isSet();
    }

    /** Shortcut for {@code name().eq(value)}; {@code null} does not filter. */
    public PetCriteria withName(String value) {
        return value == null ? this : name().eq(value);
    }

    /** A condition on {@code name}, the fluent way: {@code withName(name -> name.eq(value))}. */
    public PetCriteria withName(Consumer<TextCriterion<PetCriteria>> condition) {
        return Criteria.with(this, name, condition);
    }

    private final ComparableCriterion<PetCriteria, AnimalSize> size = new ComparableCriterion<>(this, "size");

    public ComparableCriterion<PetCriteria, AnimalSize> size() {
        return size;
    }

    public boolean hasSize() {
        return size.isSet();
    }

    /** Shortcut for {@code size().eq(value)}; {@code null} does not filter. */
    public PetCriteria withSize(AnimalSize value) {
        return value == null ? this : size().eq(value);
    }

    /** A condition on {@code size}, the fluent way: {@code withSize(size -> size.eq(value))}. */
    public PetCriteria withSize(Consumer<ComparableCriterion<PetCriteria, AnimalSize>> condition) {
        return Criteria.with(this, size, condition);
    }

    private final ComparableCriterion<PetCriteria, Long> fatherId = new ComparableCriterion<>(this, "fatherId");

    public ComparableCriterion<PetCriteria, Long> fatherId() {
        return fatherId;
    }

    public boolean hasFatherId() {
        return fatherId.isSet();
    }

    /** Shortcut for {@code fatherId().eq(value)}; {@code null} does not filter. */
    public PetCriteria withFatherId(Long value) {
        return value == null ? this : fatherId().eq(value);
    }

    /** A condition on {@code fatherId}, the fluent way: {@code withFatherId(fatherId -> fatherId.eq(value))}. */
    public PetCriteria withFatherId(Consumer<ComparableCriterion<PetCriteria, Long>> condition) {
        return Criteria.with(this, fatherId, condition);
    }

    private final ComparableCriterion<PetCriteria, Long> motherId = new ComparableCriterion<>(this, "motherId");

    public ComparableCriterion<PetCriteria, Long> motherId() {
        return motherId;
    }

    public boolean hasMotherId() {
        return motherId.isSet();
    }

    /** Shortcut for {@code motherId().eq(value)}; {@code null} does not filter. */
    public PetCriteria withMotherId(Long value) {
        return value == null ? this : motherId().eq(value);
    }

    /** A condition on {@code motherId}, the fluent way: {@code withMotherId(motherId -> motherId.eq(value))}. */
    public PetCriteria withMotherId(Consumer<ComparableCriterion<PetCriteria, Long>> condition) {
        return Criteria.with(this, motherId, condition);
    }

    /**
     * Every word in the name, the customer's name, or the breed's or the species' name in the ambient's language,
     * accents and case aside.
     */
    private final WordsCriterion<PetCriteria> search = new WordsCriterion<>(this, "search");

    public WordsCriterion<PetCriteria> search() {
        return search;
    }

    public boolean hasSearch() {
        return search.isSet();
    }

    /** Shortcut for {@code search().words(text)}: every word of the text. */
    public PetCriteria withSearch(String text) {
        return search().words(text);
    }

    /** A condition on {@code search}, the fluent way: {@code withSearch(search -> search.eq(value))}. */
    public PetCriteria withSearch(Consumer<WordsCriterion<PetCriteria>> condition) {
        return Criteria.with(this, search, condition);
    }

    @Override
    public List<Criterion<?, ?>> criterions() {
        return List.of(petId, customerId, speciesId, breedId, name, size, fatherId, motherId, search);
    }

    // :: Alternative groups

    private List<PetCriteria> anyOf = List.of();

    @Override
    public List<PetCriteria> anyOf() {
        return anyOf;
    }

    public boolean hasAnyOf() {
        return !anyOf.isEmpty();
    }

    /** The alternative groups (see {@link Criteria#anyOf()}); replaces the previous ones. */
    public PetCriteria withAnyOf(List<PetCriteria> groups) {
        this.anyOf = groups == null ? List.of() : Collections.unmodifiableList(new ArrayList<>(groups));
        return this;
    }

    /** The alternative groups (see {@link Criteria#anyOf()}); replaces the previous ones. */
    public PetCriteria withAnyOf(PetCriteria... groups) {
        return withAnyOf(Arrays.asList(groups));
    }

    // :: Order By

    /** What the pets order by. */
    public enum Field {
        ID,
        /** The name, in the ambient language's order; an empty one last. */
        NAME,
        /** Their customer's name, in the ambient language's order. */
        CUSTOMER_NAME,
        /** Their species' name in the ambient language, in its order. */
        SPECIES_NAME,
        /** Their breed's name in the ambient language, in its order; none last. */
        BREED_NAME,
        /** The birth day; unknown last. */
        BIRTH,
        /** The size, from the smallest: S, M, L, XL. */
        SIZE
    }

    private List<SortTerm<Field>> orderBy = List.of();

    /** The terms the rows come in, the tie broken by the key; none: by key. */
    public List<SortTerm<Field>> orderBy() {
        return orderBy;
    }

    @SafeVarargs
    public final PetCriteria withOrderBy(SortTerm<Field>... terms) {
        this.orderBy = List.of(terms);
        return this;
    }

    public PetCriteria withOrderBy(List<SortTerm<Field>> terms) {
        this.orderBy = terms == null ? List.of() : List.copyOf(terms);
        return this;
    }
}
