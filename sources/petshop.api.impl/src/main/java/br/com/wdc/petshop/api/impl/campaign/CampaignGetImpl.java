package br.com.wdc.petshop.api.impl.campaign;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.campaign.CampaignGet;
import br.com.wdc.petshop.api.campaign.CampaignStructs.CampaignRow;
import br.com.wdc.petshop.api.impl.PetshopAmbients;

/** A campaign, with its content. */
public final class CampaignGetImpl implements ApiImpl<CampaignGet, CampaignRow> {

    @Override
    public CampaignRow run(CampaignGet action, ApiContext context) {
        context.requireUser();
        return new AuxCampaignLookup(PetshopAmbients.of(context)).row(action.campaignId());
    }
}
