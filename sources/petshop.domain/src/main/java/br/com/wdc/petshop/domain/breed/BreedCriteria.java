package br.com.wdc.petshop.domain.breed;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

import br.com.wdc.framework.domain.criteria.ComparableCriterion;
import br.com.wdc.framework.domain.criteria.Criteria;
import br.com.wdc.framework.domain.criteria.Criterion;
import br.com.wdc.framework.domain.criteria.TextCriterion;

/** The breeds' criteria. No ordering is provisioned: the breeds come by key. */
public class BreedCriteria implements Criteria {

    // :: Projection

    private Breed projection;

    public Breed projection() {
        return projection;
    }

    public BreedCriteria withProjection(Breed projection) {
        this.projection = projection;
        return this;
    }

    // :: Criteria

    private final ComparableCriterion<BreedCriteria, Long> breedId = new ComparableCriterion<>(this, "breedId");

    public ComparableCriterion<BreedCriteria, Long> breedId() {
        return breedId;
    }

    public boolean hasBreedId() {
        return breedId.isSet();
    }

    /** Shortcut for {@code breedId().eq(value)}; {@code null} does not filter. */
    public BreedCriteria withBreedId(Long value) {
        return value == null ? this : breedId().eq(value);
    }

    /** A condition on {@code breedId}, the fluent way: {@code withBreedId(breedId -> breedId.eq(value))}. */
    public BreedCriteria withBreedId(Consumer<ComparableCriterion<BreedCriteria, Long>> condition) {
        condition.accept(breedId);
        return this;
    }

    private final ComparableCriterion<BreedCriteria, String> speciesId = new ComparableCriterion<>(this, "speciesId");

    public ComparableCriterion<BreedCriteria, String> speciesId() {
        return speciesId;
    }

    public boolean hasSpeciesId() {
        return speciesId.isSet();
    }

    /** Shortcut for {@code speciesId().eq(value)}; {@code null} does not filter. */
    public BreedCriteria withSpeciesId(String value) {
        return value == null ? this : speciesId().eq(value);
    }

    /** A condition on {@code speciesId}, the fluent way: {@code withSpeciesId(speciesId -> speciesId.eq(value))}. */
    public BreedCriteria withSpeciesId(Consumer<ComparableCriterion<BreedCriteria, String>> condition) {
        condition.accept(speciesId);
        return this;
    }

    /** Compared in the request's language. */
    private final TextCriterion<BreedCriteria> group = new TextCriterion<>(this, "group");

    public TextCriterion<BreedCriteria> group() {
        return group;
    }

    public boolean hasGroup() {
        return group.isSet();
    }

    /** Shortcut for {@code group().eq(value)}; {@code null} does not filter. */
    public BreedCriteria withGroup(String value) {
        return value == null ? this : group().eq(value);
    }

    /** A condition on {@code group}, the fluent way: {@code withGroup(group -> group.eq(value))}. */
    public BreedCriteria withGroup(Consumer<TextCriterion<BreedCriteria>> condition) {
        condition.accept(group);
        return this;
    }

    /** Compared in the request's language. */
    private final TextCriterion<BreedCriteria> name = new TextCriterion<>(this, "name");

    public TextCriterion<BreedCriteria> name() {
        return name;
    }

    public boolean hasName() {
        return name.isSet();
    }

    /** Shortcut for {@code name().eq(value)}; {@code null} does not filter. */
    public BreedCriteria withName(String value) {
        return value == null ? this : name().eq(value);
    }

    /** A condition on {@code name}, the fluent way: {@code withName(name -> name.eq(value))}. */
    public BreedCriteria withName(Consumer<TextCriterion<BreedCriteria>> condition) {
        condition.accept(name);
        return this;
    }

    @Override
    public List<Criterion<?, ?>> criterions() {
        return List.of(breedId, speciesId, group, name);
    }

    // :: Alternative groups

    private List<BreedCriteria> anyOf = List.of();

    @Override
    public List<BreedCriteria> anyOf() {
        return anyOf;
    }

    public boolean hasAnyOf() {
        return !anyOf.isEmpty();
    }

    /** The alternative groups (see {@link Criteria#anyOf()}); replaces the previous ones. */
    public BreedCriteria withAnyOf(List<BreedCriteria> groups) {
        this.anyOf = groups == null ? List.of() : Collections.unmodifiableList(new ArrayList<>(groups));
        return this;
    }

    /** The alternative groups (see {@link Criteria#anyOf()}); replaces the previous ones. */
    public BreedCriteria withAnyOf(BreedCriteria... groups) {
        return withAnyOf(Arrays.asList(groups));
    }
}
