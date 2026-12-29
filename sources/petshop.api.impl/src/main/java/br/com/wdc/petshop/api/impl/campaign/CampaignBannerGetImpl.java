package br.com.wdc.petshop.api.impl.campaign;

import static br.com.wdc.framework.domain.projection.ProjectionValues.PV;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.petshop.api.campaign.CampaignBannerGet;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.domain.campaign.Campaign;

/** A campaign's drawn banner, for any member of the staff: by its key and its title in the request's language. */
public final class CampaignBannerGetImpl implements ApiCall<CampaignBannerGet, byte[]> {

    private final ApiContext context;

    private final Repos repos;

    CampaignBannerGetImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public byte[] run(CampaignBannerGet action) {
        this.context.requireUser();
        var campaign = new AuxCampaignLookup(this.repos).find(action.campaignId(), new Campaign()
                .withId(PV.i64)
                .withTitle(PV.str));
        return AuxCampaignBanners.svg(campaign.id(), campaign.title());
    }
}
