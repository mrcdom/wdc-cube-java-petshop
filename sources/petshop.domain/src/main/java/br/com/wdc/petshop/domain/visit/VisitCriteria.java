package br.com.wdc.petshop.domain.visit;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

import br.com.wdc.framework.domain.criteria.ComparableCriterion;
import br.com.wdc.framework.domain.criteria.Criteria;
import br.com.wdc.framework.domain.criteria.Criterion;

/** The visits' criteria. */
public class VisitCriteria implements Criteria {

    // :: Projection

    private Visit projection;

    public Visit projection() {
        return projection;
    }

    public VisitCriteria withProjection(Visit projection) {
        this.projection = projection;
        return this;
    }

    // :: Criteria

    private final ComparableCriterion<VisitCriteria, Long> visitId = new ComparableCriterion<>(this, "visitId");

    public ComparableCriterion<VisitCriteria, Long> visitId() {
        return visitId;
    }

    public boolean hasVisitId() {
        return visitId.isSet();
    }

    /** Shortcut for {@code visitId().eq(value)}; {@code null} does not filter. */
    public VisitCriteria withVisitId(Long value) {
        return value == null ? this : visitId().eq(value);
    }

    /** A condition on {@code visitId}, the fluent way: {@code withVisitId(visitId -> visitId.eq(value))}. */
    public VisitCriteria withVisitId(Consumer<ComparableCriterion<VisitCriteria, Long>> condition) {
        condition.accept(visitId);
        return this;
    }

    private final ComparableCriterion<VisitCriteria, Long> unitId = new ComparableCriterion<>(this, "unitId");

    public ComparableCriterion<VisitCriteria, Long> unitId() {
        return unitId;
    }

    public boolean hasUnitId() {
        return unitId.isSet();
    }

    /** Shortcut for {@code unitId().eq(value)}; {@code null} does not filter. */
    public VisitCriteria withUnitId(Long value) {
        return value == null ? this : unitId().eq(value);
    }

    /** A condition on {@code unitId}, the fluent way: {@code withUnitId(unitId -> unitId.eq(value))}. */
    public VisitCriteria withUnitId(Consumer<ComparableCriterion<VisitCriteria, Long>> condition) {
        condition.accept(unitId);
        return this;
    }

    private final ComparableCriterion<VisitCriteria, Long> petId = new ComparableCriterion<>(this, "petId");

    public ComparableCriterion<VisitCriteria, Long> petId() {
        return petId;
    }

    public boolean hasPetId() {
        return petId.isSet();
    }

    /** Shortcut for {@code petId().eq(value)}; {@code null} does not filter. */
    public VisitCriteria withPetId(Long value) {
        return value == null ? this : petId().eq(value);
    }

    /** A condition on {@code petId}, the fluent way: {@code withPetId(petId -> petId.eq(value))}. */
    public VisitCriteria withPetId(Consumer<ComparableCriterion<VisitCriteria, Long>> condition) {
        condition.accept(petId);
        return this;
    }

    private final ComparableCriterion<VisitCriteria, Long> professionalId = new ComparableCriterion<>(this,
            "professionalId");

    public ComparableCriterion<VisitCriteria, Long> professionalId() {
        return professionalId;
    }

    public boolean hasProfessionalId() {
        return professionalId.isSet();
    }

    /** Shortcut for {@code professionalId().eq(value)}; {@code null} does not filter. */
    public VisitCriteria withProfessionalId(Long value) {
        return value == null ? this : professionalId().eq(value);
    }

    /**
     * A condition on {@code professionalId}, the fluent way:
     * {@code withProfessionalId(professionalId -> professionalId.eq(value))}.
     */
    public VisitCriteria withProfessionalId(Consumer<ComparableCriterion<VisitCriteria, Long>> condition) {
        condition.accept(professionalId);
        return this;
    }

    private final ComparableCriterion<VisitCriteria, VisitStatus> status = new ComparableCriterion<>(this, "status");

    public ComparableCriterion<VisitCriteria, VisitStatus> status() {
        return status;
    }

    public boolean hasStatus() {
        return status.isSet();
    }

    /** Shortcut for {@code status().eq(value)}; {@code null} does not filter. */
    public VisitCriteria withStatus(VisitStatus value) {
        return value == null ? this : status().eq(value);
    }

    /** A condition on {@code status}, the fluent way: {@code withStatus(status -> status.eq(value))}. */
    public VisitCriteria withStatus(Consumer<ComparableCriterion<VisitCriteria, VisitStatus>> condition) {
        condition.accept(status);
        return this;
    }

    private final ComparableCriterion<VisitCriteria, LocalDateTime> start = new ComparableCriterion<>(this, "start");

    public ComparableCriterion<VisitCriteria, LocalDateTime> start() {
        return start;
    }

    public boolean hasStart() {
        return start.isSet();
    }

    /** Shortcut for {@code start().eq(value)}; {@code null} does not filter. */
    public VisitCriteria withStart(LocalDateTime value) {
        return value == null ? this : start().eq(value);
    }

    /** A condition on {@code start}, the fluent way: {@code withStart(start -> start.eq(value))}. */
    public VisitCriteria withStart(Consumer<ComparableCriterion<VisitCriteria, LocalDateTime>> condition) {
        condition.accept(start);
        return this;
    }

    @Override
    public List<Criterion<?, ?>> criterions() {
        return List.of(visitId, unitId, petId, professionalId, status, start);
    }

    // :: Alternative groups

    private List<VisitCriteria> anyOf = List.of();

    @Override
    public List<VisitCriteria> anyOf() {
        return anyOf;
    }

    public boolean hasAnyOf() {
        return !anyOf.isEmpty();
    }

    /** The alternative groups (see {@link Criteria#anyOf()}); replaces the previous ones. */
    public VisitCriteria withAnyOf(List<VisitCriteria> groups) {
        this.anyOf = groups == null ? List.of() : Collections.unmodifiableList(new ArrayList<>(groups));
        return this;
    }

    /** The alternative groups (see {@link Criteria#anyOf()}); replaces the previous ones. */
    public VisitCriteria withAnyOf(VisitCriteria... groups) {
        return withAnyOf(Arrays.asList(groups));
    }

    // :: Order By

    private OrderBy orderBy;

    public OrderBy orderBy() {
        return orderBy;
    }

    public VisitCriteria withOrderBy(OrderBy orderBy) {
        this.orderBy = orderBy;
        return this;
    }

    /** Provisioned orderings: each one a complete ordering, the tie broken by the key. */
    public enum OrderBy {
        /** By start, then by professional: the schedule's order. */
        BY_START,
    }
}
