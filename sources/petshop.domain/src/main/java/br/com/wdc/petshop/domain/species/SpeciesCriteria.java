package br.com.wdc.petshop.domain.species;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import br.com.wdc.framework.domain.criteria.ComparableCriterion;
import br.com.wdc.framework.domain.criteria.Criteria;
import br.com.wdc.framework.domain.criteria.Criterion;
import br.com.wdc.framework.domain.criteria.TextCriterion;

/** Search criteria for {@link Unit}. */
/** The species' criteria. No ordering is provisioned: the species come in the order they were made. */
public class SpeciesCriteria implements Criteria {

    // :: Projection

    private Species projection;

    public Species projection() {
        return projection;
    }

    public SpeciesCriteria withProjection(Species projection) {
        this.projection = projection;
        return this;
    }

    // :: Criteria

    private final ComparableCriterion<SpeciesCriteria, String> speciesId = new ComparableCriterion<>(this, "speciesId");

    public ComparableCriterion<SpeciesCriteria, String> speciesId() {
        return speciesId;
    }

    public boolean hasSpeciesId() {
        return speciesId.isSet();
    }

    /** Shortcut for {@code speciesId().eq(value)}; {@code null} does not filter. */
    public SpeciesCriteria withSpeciesId(String value) {
        return value == null ? this : speciesId().eq(value);
    }

    /** Compared in the request's language. */
    private final TextCriterion<SpeciesCriteria> name = new TextCriterion<>(this, "name");

    public TextCriterion<SpeciesCriteria> name() {
        return name;
    }

    public boolean hasName() {
        return name.isSet();
    }

    /** Shortcut for {@code name().eq(value)}; {@code null} does not filter. */
    public SpeciesCriteria withName(String value) {
        return value == null ? this : name().eq(value);
    }

    @Override
    public List<Criterion<?, ?>> criterions() {
        return List.of(speciesId, name);
    }

    // :: Alternative groups

    private List<SpeciesCriteria> anyOf = List.of();

    @Override
    public List<SpeciesCriteria> anyOf() {
        return anyOf;
    }

    public boolean hasAnyOf() {
        return !anyOf.isEmpty();
    }

    /** The alternative groups (see {@link Criteria#anyOf()}); replaces the previous ones. */
    public SpeciesCriteria withAnyOf(List<SpeciesCriteria> groups) {
        this.anyOf = groups == null ? List.of() : Collections.unmodifiableList(new ArrayList<>(groups));
        return this;
    }

    /** The alternative groups (see {@link Criteria#anyOf()}); replaces the previous ones. */
    public SpeciesCriteria withAnyOf(SpeciesCriteria... groups) {
        return withAnyOf(Arrays.asList(groups));
    }
}
