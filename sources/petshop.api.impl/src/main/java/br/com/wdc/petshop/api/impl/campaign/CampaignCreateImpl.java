package br.com.wdc.petshop.api.impl.campaign;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.campaign.CampaignCreate;
import br.com.wdc.petshop.api.campaign.CampaignStructs.CampaignRow;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.domain.campaign.Campaign;
import br.com.wdc.petshop.domain.campaign.CampaignRepository;

/** Registers a campaign: a draft, or scheduled with its recipients fixed. */
public final class CampaignCreateImpl implements ApiImpl<CampaignCreate, CampaignRow> {

    @Override
    public CampaignRow run(CampaignCreate action, ApiContext context) {
        context.requireRole(CampaignCreate.ROLES);
        var ambient = PetshopAmbients.of(context);
        var reader = new AuxCampaignFieldsReader(ambient);
        var campaign = reader.read(action.fields(), new Campaign(), null);
        CampaignRepository.BEAN.get()
                .with(ambient)
                .insert(campaign);
        reader.writeRecipients(campaign);
        return new AuxCampaignLookup(ambient).row(campaign.id());
    }
}
