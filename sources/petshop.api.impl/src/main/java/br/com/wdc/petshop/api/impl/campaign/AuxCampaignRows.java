package br.com.wdc.petshop.api.impl.campaign;

import static br.com.wdc.framework.domain.projection.ProjectionValues.PV;

import br.com.wdc.petshop.api.campaign.CampaignStructs.Audience;
import br.com.wdc.petshop.api.campaign.CampaignStructs.CampaignRow;
import br.com.wdc.petshop.api.campaign.CampaignStructs.CampaignSummary;
import br.com.wdc.petshop.api.campaign.CampaignStructs;
import br.com.wdc.petshop.api.customer.CustomerStructs;
import br.com.wdc.petshop.api.impl.Codes;
import br.com.wdc.petshop.domain.campaign.Campaign;
import br.com.wdc.petshop.domain.campaign.CampaignAudience;
import br.com.wdc.petshop.domain.campaign.CampaignStatus;
import br.com.wdc.petshop.domain.customer.CustomerSituation;
import br.com.wdc.petshop.domain.filerecord.FileRecord;
import br.com.wdc.petshop.domain.species.Species;
import br.com.wdc.petshop.domain.unit.Unit;

/** A campaign mapped: the projections the actions read it with, and its rows. */
final class AuxCampaignRows {

    private AuxCampaignRows() {
    }

    /** The fields a row reads: the content, the banner's key (its file read apart), the recipients' count. */
    static Campaign projection(boolean withHtml) {
        var campaign = withAudience(new Campaign()).withId(PV.i64)
                .withTitle(PV.str)
                .withStatus(CampaignStatus.DRAFT)
                .withRecipientCount(PV.i32)
                .withBanner(new FileRecord().withId(PV.i64));
        return withHtml ? campaign.withHtml(PV.str) : campaign;
    }

    /** What a write compares: the scalars and the banner's key (the recipients are written in the database). */
    static Campaign recordProjection() {
        return withAudience(new Campaign()).withId(PV.i64)
                .withTitle(PV.str)
                .withHtml(PV.str)
                .withStatus(CampaignStatus.DRAFT)
                .withBanner(new FileRecord().withId(PV.i64));
    }

    private static Campaign withAudience(Campaign projection) {
        return projection.withAudienceSpecies(new Species().withId(PV.str))
                .withAudienceUnit(new Unit().withId(PV.i64))
                .withAudienceMarketing(PV.bool)
                .withAudienceSituation(CustomerSituation.ACTIVE);
    }

    /** An audience, as the actions answer it. */
    static Audience audienceOf(CampaignAudience audience) {
        return new Audience(audience.speciesId(), audience.unitId(), audience.marketing(), Codes.as(
                CustomerStructs.CustomerSituation.class, audience.situation()));
    }

    static CampaignSummary summaryOf(Campaign campaign, AuxCampaignBanners.Banner banner) {
        return new CampaignSummary(campaign.id(), campaign.title(),
                Codes.as(CampaignStructs.CampaignStatus.class, campaign
                        .status()),
                audienceOf(CampaignAudience.of(campaign)),
                campaign.recipientCount() == null ? 0 : campaign.recipientCount(),
                banner.key(), banner.file());
    }

    /** The row of a campaign read with {@code projection(true)}. */
    static CampaignRow rowOf(Campaign campaign, AuxCampaignBanners.Banner banner) {
        return new CampaignRow(campaign.id(), campaign.title(), campaign.html(),
                Codes.as(CampaignStructs.CampaignStatus.class, campaign
                        .status()),
                audienceOf(CampaignAudience.of(campaign)),
                campaign.recipientCount() == null ? 0 : campaign.recipientCount(),
                banner.key(), banner.file());
    }
}
