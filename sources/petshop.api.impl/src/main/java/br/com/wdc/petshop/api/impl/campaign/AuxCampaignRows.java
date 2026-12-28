package br.com.wdc.petshop.api.impl.campaign;

import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.campaign.CampaignStructs.Audience;
import br.com.wdc.petshop.api.campaign.CampaignStructs.CampaignRow;
import br.com.wdc.petshop.api.campaign.CampaignStructs.CampaignSummary;
import br.com.wdc.petshop.api.campaign.CampaignStructs;
import br.com.wdc.petshop.api.customer.CustomerStructs;
import br.com.wdc.petshop.api.file.FileStructs.FileSummary;
import br.com.wdc.petshop.api.impl.Codes;
import br.com.wdc.petshop.domain.campaign.Campaign;
import br.com.wdc.petshop.domain.campaign.CampaignAudience;
import br.com.wdc.petshop.domain.campaign.CampaignRecipient;
import br.com.wdc.petshop.domain.campaign.CampaignStatus;
import br.com.wdc.petshop.domain.customer.Customer;
import br.com.wdc.petshop.domain.customer.CustomerSituation;
import br.com.wdc.petshop.domain.filerecord.FileRecord;
import br.com.wdc.petshop.domain.species.Species;
import br.com.wdc.petshop.domain.unit.Unit;

/** A campaign mapped: the projections the actions read it with, and its rows. */
final class AuxCampaignRows {

    private AuxCampaignRows() {
    }

    /** The fields a row reads: the content, the banner's file, the recipients' count. */
    static Campaign projection(boolean withHtml) {
        var pv = ProjectionValues.INSTANCE;
        var campaign = withAudience(new Campaign()).withId(pv.i64)
                .withTitle(pv.str)
                .withStatus(CampaignStatus.DRAFT)
                .withRecipientCount(pv.i32)
                .withBanner(new FileRecord().withId(pv.i64)
                        .withName(pv.str)
                        .withType(pv.str)
                        .withSize(pv.i32));
        return withHtml ? campaign.withHtml(pv.str) : campaign;
    }

    /** What a write compares: the scalars, the banner's key and the recipients. */
    static Campaign recordProjection() {
        var pv = ProjectionValues.INSTANCE;
        return withAudience(new Campaign()).withId(pv.i64)
                .withTitle(pv.str)
                .withHtml(pv.str)
                .withStatus(CampaignStatus.DRAFT)
                .withBanner(new FileRecord().withId(pv.i64))
                .withRecipients(pv.singletonList(new CampaignRecipient().withCustomer(new Customer().withId(pv.i64)),
                        null));
    }

    private static Campaign withAudience(Campaign projection) {
        var pv = ProjectionValues.INSTANCE;
        return projection.withAudienceSpecies(new Species().withId(pv.str))
                .withAudienceUnit(new Unit().withId(pv.i64))
                .withAudienceMarketing(pv.bool)
                .withAudienceSituation(CustomerSituation.ACTIVE);
    }

    /** An audience, as the actions answer it. */
    static Audience audienceOf(CampaignAudience audience) {
        return new Audience(audience.speciesId(), audience.unitId(), audience.marketing(), Codes.as(
                CustomerStructs.CustomerSituation.class, audience.situation()));
    }

    static FileSummary bannerOf(Campaign campaign) {
        var banner = campaign.banner();
        return banner == null || banner.id() == null ? null
                : new FileSummary(banner.id(), banner.name(), banner.type(), banner.size());
    }

    static CampaignSummary summaryOf(Campaign campaign) {
        return new CampaignSummary(campaign.id(), campaign.title(), Codes.as(CampaignStructs.CampaignStatus.class, campaign
                .status()), audienceOf(CampaignAudience.of(campaign)), campaign.recipientCount() == null ? 0 : campaign.recipientCount(),
                bannerOf(campaign));
    }

    /** The row of a campaign read with {@code projection(true)}. */
    static CampaignRow rowOf(Campaign campaign) {
        return new CampaignRow(campaign.id(), campaign.title(), campaign.html(), Codes.as(CampaignStructs.CampaignStatus.class, campaign
                .status()), audienceOf(CampaignAudience.of(campaign)), campaign.recipientCount() == null ? 0 : campaign.recipientCount(),
                bannerOf(campaign));
    }
}
