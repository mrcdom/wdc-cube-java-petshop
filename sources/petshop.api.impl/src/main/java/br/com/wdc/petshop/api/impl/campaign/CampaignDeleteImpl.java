package br.com.wdc.petshop.api.impl.campaign;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.campaign.CampaignDelete;
import br.com.wdc.petshop.api.campaign.CampaignStructs;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.domain.campaign.CampaignCriteria;
import br.com.wdc.petshop.domain.campaign.CampaignRepository;
import br.com.wdc.petshop.domain.campaign.CampaignStatus;

/** Deletes a campaign not sent, with its recipients. */
public final class CampaignDeleteImpl implements ApiImpl<CampaignDelete, Void> {

    @Override
    public Void run(CampaignDelete action, ApiContext context) {
        context.requireRole(CampaignDelete.ROLES);
        var campaigns = CampaignRepository.BEAN.get()
                .with(PetshopAmbients.of(context));
        var stored = action.campaignId() == null ? null
                : campaigns.fetchById(action.campaignId(), Campaigns.projection(false));
        if (stored == null) {
            throw new ApiException(CampaignStructs.Error.CAMPAIGN_NOT_FOUND);
        }
        if (stored.status() == CampaignStatus.SENT) {
            throw new ApiException(CampaignStructs.Error.SENT_DELETE);
        }
        campaigns.delete(new CampaignCriteria().withCampaignId(stored.id()));
        return null;
    }
}
