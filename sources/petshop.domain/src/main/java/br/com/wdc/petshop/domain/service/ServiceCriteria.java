package br.com.wdc.petshop.domain.service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import br.com.wdc.framework.domain.criteria.ComparableCriterion;
import br.com.wdc.framework.domain.criteria.Criteria;
import br.com.wdc.framework.domain.criteria.Criterion;

/** The services' criteria. Without ordering, by key. */
public class ServiceCriteria implements Criteria {

    // :: Projection

    private Service projection;

    public Service projection() {
        return projection;
    }

    public ServiceCriteria withProjection(Service projection) {
        this.projection = projection;
        return this;
    }

    // :: Criteria

    private final ComparableCriterion<ServiceCriteria, Long> serviceId = new ComparableCriterion<>(this, "serviceId");

    public ComparableCriterion<ServiceCriteria, Long> serviceId() {
        return serviceId;
    }

    public boolean hasServiceId() {
        return serviceId.isSet();
    }

    /** Shortcut for {@code serviceId().eq(value)}; {@code null} does not filter. */
    public ServiceCriteria withServiceId(Long value) {
        return value == null ? this : serviceId().eq(value);
    }

    private final ComparableCriterion<ServiceCriteria, ServiceCategory> category = new ComparableCriterion<>(this, "category");

    public ComparableCriterion<ServiceCriteria, ServiceCategory> category() {
        return category;
    }

    public boolean hasCategory() {
        return category.isSet();
    }

    /** Shortcut for {@code category().eq(value)}; {@code null} does not filter. */
    public ServiceCriteria withCategory(ServiceCategory value) {
        return value == null ? this : category().eq(value);
    }

    @Override
    public List<Criterion<?, ?>> criterions() {
        return List.of(serviceId, category);
    }

    // :: Alternative groups

    private List<ServiceCriteria> anyOf = List.of();

    @Override
    public List<ServiceCriteria> anyOf() {
        return anyOf;
    }

    public boolean hasAnyOf() {
        return !anyOf.isEmpty();
    }

    /** The alternative groups (see {@link Criteria#anyOf()}); replaces the previous ones. */
    public ServiceCriteria withAnyOf(List<ServiceCriteria> groups) {
        this.anyOf = groups == null ? List.of() : Collections.unmodifiableList(new ArrayList<>(groups));
        return this;
    }

    /** The alternative groups (see {@link Criteria#anyOf()}); replaces the previous ones. */
    public ServiceCriteria withAnyOf(ServiceCriteria... groups) {
        return withAnyOf(Arrays.asList(groups));
    }
}
