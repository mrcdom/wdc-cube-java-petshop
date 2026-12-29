package br.com.wdc.petshop.api.impl.campaign;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.campaign.CampaignDelete;
import br.com.wdc.petshop.api.campaign.CampaignStructs;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.domain.campaign.CampaignCriteria;
import br.com.wdc.petshop.domain.campaign.CampaignStatus;

/** Deletes a campaign not sent, with its recipients. */
public final class CampaignDeleteImpl implements ApiImpl<CampaignDelete, Void> {

    @Override
    public Void run(CampaignDelete action, ApiContext context) {
        context.requireRole(CampaignDelete.ROLES);
        var repos = Repos.of(context);
        var stored = new AuxCampaignLookup(repos).find(action.campaignId(), AuxCampaignRows.projection(false));
        if (stored.status() == CampaignStatus.SENT) {
            throw new ApiException(CampaignStructs.Error.SENT_DELETE);
        }
        repos.campaigns()
                .delete(new CampaignCriteria().withCampaignId(stored.id()));
        return null;
    }
}
