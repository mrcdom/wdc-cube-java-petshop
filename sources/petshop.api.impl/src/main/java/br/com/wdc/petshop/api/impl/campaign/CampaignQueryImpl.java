package br.com.wdc.petshop.api.impl.campaign;

import java.util.List;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.campaign.CampaignQuery;
import br.com.wdc.petshop.api.campaign.CampaignStructs.CampaignSummary;
import br.com.wdc.petshop.api.impl.Blocks;
import br.com.wdc.petshop.api.impl.Codes;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.domain.campaign.CampaignCriteria;
import br.com.wdc.petshop.domain.campaign.CampaignRepository;
import br.com.wdc.petshop.domain.campaign.CampaignStatus;

/** The campaigns, by key, with their recipients' count and banner; of a status, when asked. */
public final class CampaignQueryImpl implements ApiImpl<CampaignQuery, List<CampaignSummary>> {

    @Override
    public List<CampaignSummary> run(CampaignQuery action, ApiContext context) {
        context.requireUser();
        var criteria = new CampaignCriteria();
        criteria.withStatus(Codes.as(CampaignStatus.class, action.status()));
        var campaigns = CampaignRepository.BEAN.get()
                .with(PetshopAmbients.of(context));
        return Blocks.all((offset, limit) -> campaigns.fetch(criteria.withProjection(AuxCampaignRows.projection(false)),
                offset, limit))
                .stream()
                .map(AuxCampaignRows::summaryOf)
                .toList();
    }
}
