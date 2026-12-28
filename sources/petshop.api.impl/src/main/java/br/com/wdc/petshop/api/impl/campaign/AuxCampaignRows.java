package br.com.wdc.petshop.api.impl.campaign;

import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.campaign.CampaignStructs.CampaignRow;
import br.com.wdc.petshop.api.campaign.CampaignStructs.CampaignSummary;
import br.com.wdc.petshop.api.file.FileStructs.FileSummary;
import br.com.wdc.petshop.domain.campaign.Campaign;
import br.com.wdc.petshop.domain.campaign.CampaignRecipient;
import br.com.wdc.petshop.domain.campaign.CampaignStatus;
import br.com.wdc.petshop.domain.customer.Customer;
import br.com.wdc.petshop.domain.filerecord.FileRecord;

/** A campaign mapped: the projections the actions read it with, and its rows. */
final class AuxCampaignRows {

    private AuxCampaignRows() {
    }

    /** The fields a row reads: the content, the banner's file, the recipients' count. */
    static Campaign projection(boolean withHtml) {
        var pv = ProjectionValues.INSTANCE;
        var campaign = new Campaign().withId(pv.i64)
                .withTitle(pv.str)
                .withAudienceFilter(pv.str)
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
        return new Campaign().withId(pv.i64)
                .withTitle(pv.str)
                .withHtml(pv.str)
                .withAudienceFilter(pv.str)
                .withStatus(CampaignStatus.DRAFT)
                .withBanner(new FileRecord().withId(pv.i64))
                .withRecipients(pv.singletonList(new CampaignRecipient().withCustomer(new Customer().withId(pv.i64)),
                        null));
    }

    static FileSummary bannerOf(Campaign campaign) {
        var banner = campaign.banner();
        return banner == null || banner.id() == null ? null
                : new FileSummary(banner.id(), banner.name(), banner.type(), banner.size());
    }

    static CampaignSummary summaryOf(Campaign campaign) {
        return new CampaignSummary(campaign.id(), campaign.title(), campaign.status()
                .name(), campaign.audienceFilter(), campaign.recipientCount() == null ? 0 : campaign.recipientCount(),
                bannerOf(campaign));
    }

    /** The row of a campaign read with {@code projection(true)}. */
    static CampaignRow rowOf(Campaign campaign) {
        return new CampaignRow(campaign.id(), campaign.title(), campaign.html(), campaign.status()
                .name(), campaign.audienceFilter(), campaign.recipientCount() == null ? 0 : campaign.recipientCount(),
                bannerOf(campaign));
    }
}
