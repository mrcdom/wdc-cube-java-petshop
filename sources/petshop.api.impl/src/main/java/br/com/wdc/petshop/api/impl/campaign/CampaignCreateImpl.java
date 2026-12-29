package br.com.wdc.petshop.api.impl.campaign;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.petshop.api.campaign.CampaignCreate;
import br.com.wdc.petshop.api.campaign.CampaignStructs.CampaignRow;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.domain.campaign.Campaign;

/** Registers a campaign: a draft, or scheduled with its recipients fixed. */
public final class CampaignCreateImpl implements ApiCall<CampaignCreate, CampaignRow> {

    private final ApiContext context;

    private final Repos repos;

    CampaignCreateImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public CampaignRow run(CampaignCreate action) {
        this.context.requireRole(CampaignCreate.ROLES);
        var reader = new AuxCampaignFieldsReader(this.repos);
        var campaign = reader.read(action.fields(), new Campaign(), null);
        this.repos.campaigns()
                .insert(campaign);
        reader.writeRecipients(campaign);
        return new AuxCampaignLookup(this.repos).row(campaign.id());
    }
}
