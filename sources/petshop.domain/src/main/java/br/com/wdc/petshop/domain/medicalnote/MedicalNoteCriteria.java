package br.com.wdc.petshop.domain.medicalnote;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

import br.com.wdc.framework.domain.criteria.ComparableCriterion;
import br.com.wdc.framework.domain.criteria.Criteria;
import br.com.wdc.framework.domain.criteria.Criterion;

/** The medical notes' criteria. */
public class MedicalNoteCriteria implements Criteria {

    // :: Projection

    private MedicalNote projection;

    public MedicalNote projection() {
        return projection;
    }

    public MedicalNoteCriteria withProjection(MedicalNote projection) {
        this.projection = projection;
        return this;
    }

    // :: Criteria

    private final ComparableCriterion<MedicalNoteCriteria, Long> noteId = new ComparableCriterion<>(this, "noteId");

    public ComparableCriterion<MedicalNoteCriteria, Long> noteId() {
        return noteId;
    }

    public boolean hasNoteId() {
        return noteId.isSet();
    }

    /** Shortcut for {@code noteId().eq(value)}; {@code null} does not filter. */
    public MedicalNoteCriteria withNoteId(Long value) {
        return value == null ? this : noteId().eq(value);
    }

    /** A condition on {@code noteId}, the fluent way: {@code withNoteId(noteId -> noteId.eq(value))}. */
    public MedicalNoteCriteria withNoteId(Consumer<ComparableCriterion<MedicalNoteCriteria, Long>> condition) {
        return Criteria.with(this, noteId, condition);
    }

    private final ComparableCriterion<MedicalNoteCriteria, Long> petId = new ComparableCriterion<>(this, "petId");

    public ComparableCriterion<MedicalNoteCriteria, Long> petId() {
        return petId;
    }

    public boolean hasPetId() {
        return petId.isSet();
    }

    /** Shortcut for {@code petId().eq(value)}; {@code null} does not filter. */
    public MedicalNoteCriteria withPetId(Long value) {
        return value == null ? this : petId().eq(value);
    }

    /** A condition on {@code petId}, the fluent way: {@code withPetId(petId -> petId.eq(value))}. */
    public MedicalNoteCriteria withPetId(Consumer<ComparableCriterion<MedicalNoteCriteria, Long>> condition) {
        return Criteria.with(this, petId, condition);
    }

    private final ComparableCriterion<MedicalNoteCriteria, Long> vetId = new ComparableCriterion<>(this, "vetId");

    public ComparableCriterion<MedicalNoteCriteria, Long> vetId() {
        return vetId;
    }

    public boolean hasVetId() {
        return vetId.isSet();
    }

    /** Shortcut for {@code vetId().eq(value)}; {@code null} does not filter. */
    public MedicalNoteCriteria withVetId(Long value) {
        return value == null ? this : vetId().eq(value);
    }

    /** A condition on {@code vetId}, the fluent way: {@code withVetId(vetId -> vetId.eq(value))}. */
    public MedicalNoteCriteria withVetId(Consumer<ComparableCriterion<MedicalNoteCriteria, Long>> condition) {
        return Criteria.with(this, vetId, condition);
    }

    private final ComparableCriterion<MedicalNoteCriteria, LocalDateTime> date = new ComparableCriterion<>(this,
            "date");

    public ComparableCriterion<MedicalNoteCriteria, LocalDateTime> date() {
        return date;
    }

    public boolean hasDate() {
        return date.isSet();
    }

    /** Shortcut for {@code date().eq(value)}; {@code null} does not filter. */
    public MedicalNoteCriteria withDate(LocalDateTime value) {
        return value == null ? this : date().eq(value);
    }

    /** A condition on {@code date}, the fluent way: {@code withDate(date -> date.eq(value))}. */
    public MedicalNoteCriteria withDate(Consumer<ComparableCriterion<MedicalNoteCriteria, LocalDateTime>> condition) {
        return Criteria.with(this, date, condition);
    }

    @Override
    public List<Criterion<?, ?>> criterions() {
        return List.of(noteId, petId, vetId, date);
    }

    // :: Alternative groups

    private List<MedicalNoteCriteria> anyOf = List.of();

    @Override
    public List<MedicalNoteCriteria> anyOf() {
        return anyOf;
    }

    public boolean hasAnyOf() {
        return !anyOf.isEmpty();
    }

    /** The alternative groups (see {@link Criteria#anyOf()}); replaces the previous ones. */
    public MedicalNoteCriteria withAnyOf(List<MedicalNoteCriteria> groups) {
        this.anyOf = groups == null ? List.of() : Collections.unmodifiableList(new ArrayList<>(groups));
        return this;
    }

    /** The alternative groups (see {@link Criteria#anyOf()}); replaces the previous ones. */
    public MedicalNoteCriteria withAnyOf(MedicalNoteCriteria... groups) {
        return withAnyOf(Arrays.asList(groups));
    }

    // :: Order By

    private OrderBy orderBy;

    public OrderBy orderBy() {
        return orderBy;
    }

    public MedicalNoteCriteria withOrderBy(OrderBy orderBy) {
        this.orderBy = orderBy;
        return this;
    }

    /** Provisioned orderings: each one a complete ordering, the tie broken by the key. */
    public enum OrderBy {
        /** The most recent note first (the pet's record). */
        MOST_RECENT_FIRST,
    }
}
