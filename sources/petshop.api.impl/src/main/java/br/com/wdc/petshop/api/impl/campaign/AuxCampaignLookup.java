package br.com.wdc.petshop.api.impl.campaign;

import java.util.List;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.petshop.api.campaign.CampaignStructs;
import br.com.wdc.petshop.api.campaign.CampaignStructs.CampaignRow;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.domain.campaign.Campaign;
import br.com.wdc.petshop.domain.campaign.CampaignRepository;

/** Finds a campaign, in the request's ambient; {@code CAMPAIGN_NOT_FOUND} when there is none. */
final class AuxCampaignLookup {

    private final Repos repos;

    private final CampaignRepository campaigns;

    AuxCampaignLookup(Repos repos) {
        this.repos = repos;
        this.campaigns = repos.campaigns();
    }

    /** The campaign, read with {@code projection}. */
    Campaign find(Long campaignId, Campaign projection) {
        var campaign = campaignId == null ? null : this.campaigns.fetchById(campaignId, projection);
        if (campaign == null) {
            throw new ApiException(CampaignStructs.Error.CAMPAIGN_NOT_FOUND);
        }
        return campaign;
    }

    /** The campaign's row. */
    CampaignRow row(Long campaignId) {
        var campaign = find(campaignId, AuxCampaignRows.projection(true));
        return AuxCampaignRows.rowOf(campaign, AuxCampaignBanners.bannersOf(this.repos, List.of(campaign))
                .get(campaign.id()));
    }
}
