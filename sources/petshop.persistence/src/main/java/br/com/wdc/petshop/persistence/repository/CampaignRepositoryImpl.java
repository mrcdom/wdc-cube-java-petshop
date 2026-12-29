package br.com.wdc.petshop.persistence.repository;

import static br.com.wdc.petshop.persistence.scheme.Sequences.SQ_CAMPAIGN;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_CAMPAIGN;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_CAMPAIGN_RECIPIENT;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_CUSTOMER;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.jooq.Condition;
import org.jooq.Field;
import org.jooq.SortField;
import org.jooq.impl.DSL;

import br.com.wdc.framework.domain.exception.InvalidRequestException;
import br.com.wdc.framework.domain.pagination.Counted;
import br.com.wdc.framework.domain.repository.RowCap;
import br.com.wdc.framework.jooq.ChangedColumns;
import br.com.wdc.framework.jooq.CriterionTranslator;
import br.com.wdc.framework.jooq.JsonChildQueryBuilder;
import br.com.wdc.framework.jooq.JsonQuery;
import br.com.wdc.framework.jooq.JsonQueryBuilder;
import br.com.wdc.petshop.domain.PetshopAmbient;
import br.com.wdc.petshop.domain.campaign.Campaign;
import br.com.wdc.petshop.domain.campaign.CampaignCriteria;
import br.com.wdc.petshop.domain.campaign.CampaignRecipient;
import br.com.wdc.petshop.domain.campaign.CampaignRepository;
import br.com.wdc.petshop.domain.campaign.CampaignStatus;
import br.com.wdc.petshop.domain.customer.Customer;
import br.com.wdc.petshop.domain.customer.CustomerCriteria;
import br.com.wdc.petshop.domain.customer.CustomerSituation;
import br.com.wdc.petshop.persistence.scheme.tables.EnCampaign;
import br.com.wdc.petshop.persistence.scheme.tables.EnCampaignRecipient;

/** The campaigns over jOOQ: the title and the content translated; the recipients an owned child list; by key. */
public class CampaignRepositoryImpl extends AmbientRepositoryImpl implements CampaignRepository {

    static TranslatedColumns titleOf(EnCampaign t) {
        return new TranslatedColumns(t.TITLE, t.TITLE_PT, t.TITLE_IT);
    }

    static TranslatedColumns htmlOf(EnCampaign t) {
        return new TranslatedColumns(t.HTML, t.HTML_PT, t.HTML_IT);
    }

    // @formatter:off
    /** A campaign's recipients, in order. */
    static final JsonQuery<CampaignRecipient, EnCampaignRecipient> RECIPIENTS = new JsonQueryBuilder<CampaignRecipient, EnCampaignRecipient>()
            .setAlias("crp")
            .setBeanFactory(CampaignRecipient::new)
            .setTableFactory(EN_CAMPAIGN_RECIPIENT::as)
            .setDSLContextSupplier(CampaignRepositoryImpl::dsl)
            .setOrdering((t, _) -> List.of(t.POSITION.asc()))
            .addI32("position", r -> r.position(), (r, v) -> r.withPosition(v), t -> t.POSITION)
            .lazy(qb -> qb
                    .addBeanField("customer", r -> r.customer(), (r, v) -> r.withCustomer(v), CustomerRepositoryImpl.QUERY,
                            cq -> cq.where()
                                    .and(cq.getChildTable().ID.eq(cq.getSuperTable().CUSTOMER_ID))
                                    .and(CustomerRepositoryImpl.applyConditions(cq)),
                            key -> key.addI64("id", t -> t.CUSTOMER_ID)))
            .build();

    public static final JsonQuery<Campaign, EnCampaign> QUERY = new JsonQueryBuilder<Campaign, EnCampaign>()
            .setAlias("cp")
            .setBeanFactory(Campaign::new)
            .setTableFactory(EN_CAMPAIGN::as)
            .setDSLContextSupplier(CampaignRepositoryImpl::dsl)
            .setOrdering(CampaignRepositoryImpl::orderingOf)
            .addI64("id",             c -> c.id(),             (c, v) -> c.withId(v),             t -> t.ID)
            .addStr("title",          c -> c.title(),          (c, v) -> c.withTitle(v),          (t, ctx) -> titleOf(t).read(ctx))
            .addStr("html",           c -> c.html(),           (c, v) -> c.withHtml(v),           (t, ctx) -> htmlOf(t).read(ctx))
            .addBit("audienceMarketing", c -> c.audienceMarketing(), (c, v) -> c.withAudienceMarketing(v), t -> t.AUDIENCE_MARKETING)
            .addEnm("audienceSituation", c -> c.audienceSituation(), (c, v) -> c.withAudienceSituation(v), CustomerSituation.class, CustomerSituation::valueOf, t -> t.AUDIENCE_SITUATION)
            .addEnm("status",         c -> c.status(),         (c, v) -> c.withStatus(v),         CampaignStatus.class, CampaignStatus::valueOf, t -> t.STATUS)
            // derived, read-only
            .addI32("recipientCount", c -> c.recipientCount(), (c, v) -> c.withRecipientCount(v), t -> recipientCountOf(t))
            .lazy(qb -> qb
                    .addBeanField("banner", c -> c.banner(), (c, v) -> c.withBanner(v), FileRecordRepositoryImpl.QUERY,
                            cq -> cq.where()
                                    .and(cq.getChildTable().ID.eq(cq.getSuperTable().BANNER_ID))
                                    .and(FileRecordRepositoryImpl.applyConditions(cq)),
                            key -> key.addI64("id", t -> t.BANNER_ID))
                    .addBeanField("audienceSpecies", c -> c.audienceSpecies(), (c, v) -> c.withAudienceSpecies(v), SpeciesRepositoryImpl.QUERY,
                            cq -> cq.where()
                                    .and(cq.getChildTable().ID.eq(cq.getSuperTable().AUDIENCE_SPECIES_ID))
                                    .and(SpeciesRepositoryImpl.applyConditions(cq)),
                            key -> key.addStr("id", t -> t.AUDIENCE_SPECIES_ID))
                    .addBeanField("audienceUnit", c -> c.audienceUnit(), (c, v) -> c.withAudienceUnit(v), UnitRepositoryImpl.QUERY,
                            cq -> cq.where()
                                    .and(cq.getChildTable().ID.eq(cq.getSuperTable().AUDIENCE_UNIT_ID))
                                    .and(UnitRepositoryImpl.applyConditions(cq)),
                            key -> key.addI64("id", t -> t.AUDIENCE_UNIT_ID))
                    .addBeanListField("recipients", c -> c.recipients(), (c, v) -> c.withRecipients(v), RECIPIENTS,
                            cq -> cq.where()
                                    .and(cq.getChildTable().CAMPAIGN_ID.eq(cq.getSuperTable().ID))))
            .build();
    // @formatter:on

    private static final OwnedChildren<org.jooq.Record> OWNED_RECIPIENTS = new OwnedChildren<>(EN_CAMPAIGN_RECIPIENT,
            EN_CAMPAIGN_RECIPIENT.CAMPAIGN_ID, EN_CAMPAIGN_RECIPIENT.POSITION);

    /** How many recipients the campaign in row {@code t} has. */
    static Field<Integer> recipientCountOf(EnCampaign t) {
        var r = EN_CAMPAIGN_RECIPIENT.as("recipient_count_r");
        return DSL.field(DSL.selectCount()
                .from(r)
                .where(r.CAMPAIGN_ID.eq(t.ID)));
    }

    public static List<SortField<?>> orderingOf(EnCampaign t, Object criteria) {
        if (criteria instanceof CampaignCriteria campaignCriteria
                && campaignCriteria.orderBy() == CampaignCriteria.OrderBy.NEWEST_FIRST) {
            return List.of(t.ID.desc());
        }
        return List.of(t.ID.asc());
    }

    public static Condition applyConditions(JsonChildQueryBuilder<?, EnCampaign> cq) {
        if (cq.getCriteria() instanceof CampaignCriteria criteria) {
            return new ApplyConditions(cq.getChildTable()).apply(criteria);
        }
        return DSL.noCondition();
    }

    public CampaignRepositoryImpl() {
        this(null);
    }

    private CampaignRepositoryImpl(PetshopAmbient ambient) {
        super(ambient);
    }

    @Override
    public CampaignRepository with(PetshopAmbient ambient) {
        return new CampaignRepositoryImpl(ambient);
    }

    @Override
    public int count(CampaignCriteria criteria) {
        return dsl().selectCount()
                .from(EN_CAMPAIGN)
                .where(new ApplyConditions(EN_CAMPAIGN).apply(criteria))
                .fetchOne()
                .value1();
    }

    @Override
    public List<Campaign> fetch(CampaignCriteria criteria, int offset, int limit) {
        var queryLimit = RowCap.queryLimit(offset, limit);
        var projection = criteria != null && criteria.projection() != null ? criteria.projection() : newProjection();
        return RowCap.fetched(limit, QUERY.withAmbient(ambient())
                .fetchToList(projection, (t, q, _) -> {
                    var step = q.where(new ApplyConditions(t).apply(criteria));
                    step.orderBy(orderingOf(t, criteria));
                    step.limit(queryLimit);
                    if (offset > 0) {
                        step.offset(offset);
                    }
                }));
    }

    /** The slice and the total the criteria picks, in one statement (framework ADR 0111). */
    @Override
    public Counted<Campaign> fetchAndCount(CampaignCriteria criteria, int offset, int limit) {
        var queryLimit = RowCap.queryLimit(offset, limit);
        var projection = criteria != null && criteria.projection() != null ? criteria.projection() : newProjection();
        var counted = QUERY.withAmbient(ambient())
                .fetchAndCount(projection, (t, _) -> new ApplyConditions(t).apply(criteria),
                        (t, _) -> orderingOf(t, criteria), offset, queryLimit);
        RowCap.fetched(limit, counted.items());
        return counted;
    }

    @Override
    public boolean insert(Campaign campaign) {
        var dsl = dsl();
        if (campaign.id() == null) {
            campaign.withId(dsl.nextval(SQ_CAMPAIGN));
        }
        var inserted = dsl.insertInto(EN_CAMPAIGN)
                .set(EN_CAMPAIGN.ID, campaign.id())
                .set(titleOf(EN_CAMPAIGN).write(campaign.title(), true, ambient()))
                .set(htmlOf(EN_CAMPAIGN).write(campaign.html(), true, ambient()))
                .set(EN_CAMPAIGN.BANNER_ID, bannerIdOf(campaign))
                .set(EN_CAMPAIGN.AUDIENCE_SPECIES_ID, audienceSpeciesIdOf(campaign))
                .set(EN_CAMPAIGN.AUDIENCE_UNIT_ID, audienceUnitIdOf(campaign))
                .set(EN_CAMPAIGN.AUDIENCE_MARKETING, Boolean.TRUE.equals(campaign.audienceMarketing()))
                .set(EN_CAMPAIGN.AUDIENCE_SITUATION, audienceSituationOf(campaign))
                .set(EN_CAMPAIGN.STATUS, campaign.status() == null ? null
                        : campaign.status()
                                .name())
                .execute() > 0;
        if (inserted) {
            OWNED_RECIPIENTS.insert(dsl, campaign.id(), campaign.recipients(), CampaignRepositoryImpl::recipientRow);
        }
        return inserted;
    }

    @Override
    public boolean update(Campaign newBean, Campaign oldBean, Campaign projection) {
        if (newBean == null) {
            throw new InvalidRequestException("update of Campaign without the new state");
        }
        var id = requireKey(newBean.id(), "update of Campaign");
        if (projection == null) {
            projection = newProjection();
            if (oldBean == null) {
                oldBean = new Campaign();
            }
        }
        var dsl = dsl();
        var columns = ChangedColumns.of(dsl, EN_CAMPAIGN, newBean, oldBean, projection);
        columns.setAll(Campaign::title, v -> titleOf(EN_CAMPAIGN).write(v, false, ambient()));
        columns.setAll(Campaign::html, v -> htmlOf(EN_CAMPAIGN).write(v, false, ambient()));
        columns.set(CampaignRepositoryImpl::bannerIdOf, EN_CAMPAIGN.BANNER_ID);
        columns.set(CampaignRepositoryImpl::audienceSpeciesIdOf, EN_CAMPAIGN.AUDIENCE_SPECIES_ID);
        columns.set(CampaignRepositoryImpl::audienceUnitIdOf, EN_CAMPAIGN.AUDIENCE_UNIT_ID);
        columns.set(Campaign::audienceMarketing, EN_CAMPAIGN.AUDIENCE_MARKETING, v -> Boolean.TRUE.equals(v));
        columns.set(Campaign::audienceSituation, EN_CAMPAIGN.AUDIENCE_SITUATION, v -> v == null ? null : v.name());
        columns.set(Campaign::status, EN_CAMPAIGN.STATUS, v -> v == null ? null : v.name());
        var updated = columns.execute(EN_CAMPAIGN.ID.eq(id));
        if (columns.changed(CampaignRepositoryImpl::recipientIdsOf)) {
            OWNED_RECIPIENTS.replace(dsl, id, newBean.recipients(), CampaignRepositoryImpl::recipientRow);
            updated = true;
        }
        return updated;
    }

    @Override
    public int writeRecipients(long campaignId, CustomerCriteria audience) {
        var dsl = dsl();
        var r = EN_CAMPAIGN_RECIPIENT;
        dsl.deleteFrom(r)
                .where(r.CAMPAIGN_ID.eq(campaignId))
                .execute();
        if (audience == null) {
            return 0;
        }
        // in the database: an audience may be every customer, none of whom has to pass through here
        var c = EN_CUSTOMER;
        return dsl.insertInto(r, r.CAMPAIGN_ID, r.POSITION, r.CUSTOMER_ID)
                .select(DSL.select(DSL.val(campaignId), DSL.rowNumber()
                        .over(DSL.orderBy(c.ID)), c.ID)
                        .from(c)
                        .where(new CustomerRepositoryImpl.ApplyConditions(c, queryContext(dsl)).apply(audience)))
                .execute();
    }

    /** Needs a criterion; takes the recipients along. */
    @Override
    public int delete(CampaignCriteria criteria) {
        requireFilter("Campaign", criteria);
        var dsl = dsl();
        var where = new ApplyConditions(EN_CAMPAIGN).apply(criteria);
        OWNED_RECIPIENTS.deleteOf(dsl, DSL.select(EN_CAMPAIGN.ID)
                .from(EN_CAMPAIGN)
                .where(where));
        return dsl.deleteFrom(EN_CAMPAIGN)
                .where(where)
                .execute();
    }

    private static Map<Field<?>, Object> recipientRow(CampaignRecipient recipient, Integer position) {
        return Map.of(EN_CAMPAIGN_RECIPIENT.CUSTOMER_ID, recipient.customer()
                .id());
    }

    private static List<Long> recipientIdsOf(Campaign campaign) {
        return campaign.recipients() == null ? null
                : campaign.recipients()
                        .stream()
                        .map(r -> idOf(r.customer()))
                        .toList();
    }

    private static Long bannerIdOf(Campaign campaign) {
        return campaign.banner() == null ? null
                : campaign.banner()
                        .id();
    }

    private static String audienceSpeciesIdOf(Campaign campaign) {
        return campaign.audienceSpecies() == null ? null
                : campaign.audienceSpecies()
                        .id();
    }

    private static Long audienceUnitIdOf(Campaign campaign) {
        return campaign.audienceUnit() == null ? null
                : campaign.audienceUnit()
                        .id();
    }

    private static String audienceSituationOf(Campaign campaign) {
        return campaign.audienceSituation() == null ? null
                : campaign.audienceSituation()
                        .name();
    }

    static final class ApplyConditions {

        private final EnCampaign t;

        ApplyConditions(EnCampaign t) {
            this.t = t;
        }

        Condition apply(CampaignCriteria criteria) {
            if (criteria == null) {
                return DSL.noCondition();
            }
            return CriterionTranslator.and(Arrays.asList(
                    CriterionTranslator.translate(this.t.ID, criteria.campaignId()),
                    CriterionTranslator.translate(this.t.STATUS, criteria.status(), CampaignStatus::name),
                    CriterionTranslator.translate(this.t.BANNER_ID, criteria.bannerId()),
                    CriterionTranslator.anyOf(criteria.anyOf(), this::apply)));
        }
    }

    private static Long idOf(Customer entity) {
        return entity == null ? null : entity.id();
    }
}
