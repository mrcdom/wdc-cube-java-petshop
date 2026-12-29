package br.com.wdc.petshop.domain.campaign;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

import br.com.wdc.framework.domain.criteria.ComparableCriterion;
import br.com.wdc.framework.domain.criteria.Criteria;
import br.com.wdc.framework.domain.criteria.Criterion;

/** The campaigns' criteria. Without ordering, by key. */
public class CampaignCriteria implements Criteria {

    // :: Projection

    private Campaign projection;

    public Campaign projection() {
        return projection;
    }

    public CampaignCriteria withProjection(Campaign projection) {
        this.projection = projection;
        return this;
    }

    // :: Criteria

    private final ComparableCriterion<CampaignCriteria, Long> campaignId = new ComparableCriterion<>(this,
            "campaignId");

    public ComparableCriterion<CampaignCriteria, Long> campaignId() {
        return campaignId;
    }

    public boolean hasCampaignId() {
        return campaignId.isSet();
    }

    /** Shortcut for {@code campaignId().eq(value)}; {@code null} does not filter. */
    public CampaignCriteria withCampaignId(Long value) {
        return value == null ? this : campaignId().eq(value);
    }

    /**
     * A condition on {@code campaignId}, the fluent way: {@code withCampaignId(campaignId -> campaignId.eq(value))}.
     */
    public CampaignCriteria withCampaignId(Consumer<ComparableCriterion<CampaignCriteria, Long>> condition) {
        condition.accept(campaignId);
        return this;
    }

    private final ComparableCriterion<CampaignCriteria, CampaignStatus> status = new ComparableCriterion<>(this,
            "status");

    public ComparableCriterion<CampaignCriteria, CampaignStatus> status() {
        return status;
    }

    public boolean hasStatus() {
        return status.isSet();
    }

    /** Shortcut for {@code status().eq(value)}; {@code null} does not filter. */
    public CampaignCriteria withStatus(CampaignStatus value) {
        return value == null ? this : status().eq(value);
    }

    /** A condition on {@code status}, the fluent way: {@code withStatus(status -> status.eq(value))}. */
    public CampaignCriteria withStatus(Consumer<ComparableCriterion<CampaignCriteria, CampaignStatus>> condition) {
        condition.accept(status);
        return this;
    }

    private final ComparableCriterion<CampaignCriteria, Long> bannerId = new ComparableCriterion<>(this, "bannerId");

    public ComparableCriterion<CampaignCriteria, Long> bannerId() {
        return bannerId;
    }

    public boolean hasBannerId() {
        return bannerId.isSet();
    }

    /** Shortcut for {@code bannerId().eq(value)}; {@code null} does not filter. */
    public CampaignCriteria withBannerId(Long value) {
        return value == null ? this : bannerId().eq(value);
    }

    /** A condition on {@code bannerId}, the fluent way: {@code withBannerId(bannerId -> bannerId.eq(value))}. */
    public CampaignCriteria withBannerId(Consumer<ComparableCriterion<CampaignCriteria, Long>> condition) {
        condition.accept(bannerId);
        return this;
    }

    @Override
    public List<Criterion<?, ?>> criterions() {
        return List.of(campaignId, status, bannerId);
    }

    // :: Alternative groups

    private List<CampaignCriteria> anyOf = List.of();

    @Override
    public List<CampaignCriteria> anyOf() {
        return anyOf;
    }

    public boolean hasAnyOf() {
        return !anyOf.isEmpty();
    }

    /** The alternative groups (see {@link Criteria#anyOf()}); replaces the previous ones. */
    public CampaignCriteria withAnyOf(List<CampaignCriteria> groups) {
        this.anyOf = groups == null ? List.of() : Collections.unmodifiableList(new ArrayList<>(groups));
        return this;
    }

    /** The alternative groups (see {@link Criteria#anyOf()}); replaces the previous ones. */
    public CampaignCriteria withAnyOf(CampaignCriteria... groups) {
        return withAnyOf(Arrays.asList(groups));
    }

    // :: Ordering

    private OrderBy orderBy;

    public OrderBy orderBy() {
        return orderBy;
    }

    public CampaignCriteria withOrderBy(OrderBy orderBy) {
        this.orderBy = orderBy;
        return this;
    }

    /** Provisioned orderings: each one a complete ordering; by key when none. */
    public enum OrderBy {
        /** The newest first: by key, descending. */
        NEWEST_FIRST,
    }
}
