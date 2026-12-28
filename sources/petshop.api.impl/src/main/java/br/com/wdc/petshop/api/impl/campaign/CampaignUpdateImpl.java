package br.com.wdc.petshop.api.impl.campaign;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.campaign.CampaignStructs;
import br.com.wdc.petshop.api.campaign.CampaignStructs.CampaignRow;
import br.com.wdc.petshop.api.campaign.CampaignUpdate;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.domain.campaign.Campaign;
import br.com.wdc.petshop.domain.campaign.CampaignRepository;
import br.com.wdc.petshop.domain.campaign.CampaignStatus;

/** Saves a campaign not sent: every field, its recipients fixed again when scheduled (and none for a draft). */
public final class CampaignUpdateImpl implements ApiImpl<CampaignUpdate, CampaignRow> {

    @Override
    public CampaignRow run(CampaignUpdate action, ApiContext context) {
        context.requireRole(CampaignUpdate.ROLES);
        var ambient = PetshopAmbients.of(context);
        var campaigns = CampaignRepository.BEAN.get()
                .with(ambient);
        var stored = action.campaignId() == null ? null
                : campaigns.fetchById(action.campaignId(), Campaigns.recordProjection());
        if (stored == null) {
            throw new ApiException(CampaignStructs.Error.CAMPAIGN_NOT_FOUND);
        }
        if (stored.status() == CampaignStatus.SENT) {
            throw new ApiException(CampaignStructs.Error.SENT_READ_ONLY);
        }
        var changed = Campaigns.read(action.fields(), new Campaign().withId(stored.id()), ambient);
        campaigns.update(changed, stored, Campaigns.recordProjection());
        return Campaigns.row(stored.id(), ambient);
    }
}
