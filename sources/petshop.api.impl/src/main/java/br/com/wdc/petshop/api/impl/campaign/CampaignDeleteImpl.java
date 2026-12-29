package br.com.wdc.petshop.api.impl.campaign;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.petshop.api.campaign.CampaignDelete;
import br.com.wdc.petshop.api.campaign.CampaignStructs;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.domain.campaign.CampaignCriteria;
import br.com.wdc.petshop.domain.campaign.CampaignStatus;

/** Deletes a campaign not sent, with its recipients. */
public final class CampaignDeleteImpl implements ApiCall<CampaignDelete, Void> {

    private final ApiContext context;

    private final Repos repos;

    CampaignDeleteImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public Void run(CampaignDelete action) {
        this.context.requireRole(CampaignDelete.ROLES);
        var stored = new AuxCampaignLookup(this.repos).find(action.campaignId(), AuxCampaignRows.projection(false));
        if (stored.status() == CampaignStatus.SENT) {
            throw new ApiException(CampaignStructs.Error.SENT_DELETE);
        }
        this.repos.campaigns()
                .delete(new CampaignCriteria().withCampaignId(stored.id()));
        return null;
    }
}
