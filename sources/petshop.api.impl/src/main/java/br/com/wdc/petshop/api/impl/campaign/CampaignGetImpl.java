package br.com.wdc.petshop.api.impl.campaign;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.petshop.api.campaign.CampaignGet;
import br.com.wdc.petshop.api.campaign.CampaignStructs.CampaignRow;
import br.com.wdc.petshop.api.impl.Repos;

/** A campaign, with its content. */
public final class CampaignGetImpl implements ApiCall<CampaignGet, CampaignRow> {

    private final ApiContext context;

    private final Repos repos;

    CampaignGetImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public CampaignRow run(CampaignGet action) {
        this.context.requireUser();
        return new AuxCampaignLookup(this.repos).row(action.campaignId());
    }
}
