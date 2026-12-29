package br.com.wdc.petshop.api.impl.campaign;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.campaign.CampaignCreate;
import br.com.wdc.petshop.api.campaign.CampaignStructs.CampaignRow;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.domain.campaign.Campaign;

/** Registers a campaign: a draft, or scheduled with its recipients fixed. */
public final class CampaignCreateImpl implements ApiImpl<CampaignCreate, CampaignRow> {

    @Override
    public CampaignRow run(CampaignCreate action, ApiContext context) {
        context.requireRole(CampaignCreate.ROLES);
        var repos = Repos.of(context);
        var reader = new AuxCampaignFieldsReader(repos);
        var campaign = reader.read(action.fields(), new Campaign(), null);
        repos.campaigns()
                .insert(campaign);
        reader.writeRecipients(campaign);
        return new AuxCampaignLookup(repos).row(campaign.id());
    }
}
