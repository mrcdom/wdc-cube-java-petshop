package br.com.wdc.petshop.api.impl.campaign;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.campaign.CampaignBannerGet;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.domain.campaign.Campaign;

/** A campaign's drawn banner, for any member of the staff: by its key and its title in the request's language. */
public final class CampaignBannerGetImpl implements ApiImpl<CampaignBannerGet, byte[]> {

    @Override
    public byte[] run(CampaignBannerGet action, ApiContext context) {
        context.requireUser();
        var pv = ProjectionValues.INSTANCE;
        var campaign = new AuxCampaignLookup(PetshopAmbients.of(context)).find(action.campaignId(), new Campaign()
                .withId(pv.i64)
                .withTitle(pv.str));
        return AuxCampaignBanners.svg(campaign.id(), campaign.title());
    }
}
