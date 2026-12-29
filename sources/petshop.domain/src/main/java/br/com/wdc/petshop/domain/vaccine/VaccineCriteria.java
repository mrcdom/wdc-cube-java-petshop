package br.com.wdc.petshop.domain.vaccine;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

import br.com.wdc.framework.domain.criteria.ComparableCriterion;
import br.com.wdc.framework.domain.criteria.Criteria;
import br.com.wdc.framework.domain.criteria.Criterion;

/** The vaccines' criteria. */
public class VaccineCriteria implements Criteria {

    // :: Projection

    private Vaccine projection;

    public Vaccine projection() {
        return projection;
    }

    public VaccineCriteria withProjection(Vaccine projection) {
        this.projection = projection;
        return this;
    }

    // :: Criteria

    private final ComparableCriterion<VaccineCriteria, Long> vaccineId = new ComparableCriterion<>(this, "vaccineId");

    public ComparableCriterion<VaccineCriteria, Long> vaccineId() {
        return vaccineId;
    }

    public boolean hasVaccineId() {
        return vaccineId.isSet();
    }

    /** Shortcut for {@code vaccineId().eq(value)}; {@code null} does not filter. */
    public VaccineCriteria withVaccineId(Long value) {
        return value == null ? this : vaccineId().eq(value);
    }

    /** A condition on {@code vaccineId}, the fluent way: {@code withVaccineId(vaccineId -> vaccineId.eq(value))}. */
    public VaccineCriteria withVaccineId(Consumer<ComparableCriterion<VaccineCriteria, Long>> condition) {
        return Criteria.with(this, vaccineId, condition);
    }

    private final ComparableCriterion<VaccineCriteria, Long> petId = new ComparableCriterion<>(this, "petId");

    public ComparableCriterion<VaccineCriteria, Long> petId() {
        return petId;
    }

    public boolean hasPetId() {
        return petId.isSet();
    }

    /** Shortcut for {@code petId().eq(value)}; {@code null} does not filter. */
    public VaccineCriteria withPetId(Long value) {
        return value == null ? this : petId().eq(value);
    }

    /** A condition on {@code petId}, the fluent way: {@code withPetId(petId -> petId.eq(value))}. */
    public VaccineCriteria withPetId(Consumer<ComparableCriterion<VaccineCriteria, Long>> condition) {
        return Criteria.with(this, petId, condition);
    }

    private final ComparableCriterion<VaccineCriteria, LocalDate> date = new ComparableCriterion<>(this, "date");

    public ComparableCriterion<VaccineCriteria, LocalDate> date() {
        return date;
    }

    public boolean hasDate() {
        return date.isSet();
    }

    /** Shortcut for {@code date().eq(value)}; {@code null} does not filter. */
    public VaccineCriteria withDate(LocalDate value) {
        return value == null ? this : date().eq(value);
    }

    /** A condition on {@code date}, the fluent way: {@code withDate(date -> date.eq(value))}. */
    public VaccineCriteria withDate(Consumer<ComparableCriterion<VaccineCriteria, LocalDate>> condition) {
        return Criteria.with(this, date, condition);
    }

    private final ComparableCriterion<VaccineCriteria, LocalDate> next = new ComparableCriterion<>(this, "next");

    public ComparableCriterion<VaccineCriteria, LocalDate> next() {
        return next;
    }

    public boolean hasNext() {
        return next.isSet();
    }

    /** Shortcut for {@code next().eq(value)}; {@code null} does not filter. */
    public VaccineCriteria withNext(LocalDate value) {
        return value == null ? this : next().eq(value);
    }

    /** A condition on {@code next}, the fluent way: {@code withNext(next -> next.eq(value))}. */
    public VaccineCriteria withNext(Consumer<ComparableCriterion<VaccineCriteria, LocalDate>> condition) {
        return Criteria.with(this, next, condition);
    }

    @Override
    public List<Criterion<?, ?>> criterions() {
        return List.of(vaccineId, petId, date, next);
    }

    // :: Alternative groups

    private List<VaccineCriteria> anyOf = List.of();

    @Override
    public List<VaccineCriteria> anyOf() {
        return anyOf;
    }

    public boolean hasAnyOf() {
        return !anyOf.isEmpty();
    }

    /** The alternative groups (see {@link Criteria#anyOf()}); replaces the previous ones. */
    public VaccineCriteria withAnyOf(List<VaccineCriteria> groups) {
        this.anyOf = groups == null ? List.of() : Collections.unmodifiableList(new ArrayList<>(groups));
        return this;
    }

    /** The alternative groups (see {@link Criteria#anyOf()}); replaces the previous ones. */
    public VaccineCriteria withAnyOf(VaccineCriteria... groups) {
        return withAnyOf(Arrays.asList(groups));
    }

    // :: Order By

    private OrderBy orderBy;

    public OrderBy orderBy() {
        return orderBy;
    }

    public VaccineCriteria withOrderBy(OrderBy orderBy) {
        this.orderBy = orderBy;
        return this;
    }

    /** Provisioned orderings: each one a complete ordering, the tie broken by the key. */
    public enum OrderBy {
        /** The most recent application first (the pet's record). */
        MOST_RECENT_FIRST,
    }
}
