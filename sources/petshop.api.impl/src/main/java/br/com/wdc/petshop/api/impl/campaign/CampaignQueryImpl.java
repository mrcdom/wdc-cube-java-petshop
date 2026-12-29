package br.com.wdc.petshop.api.impl.campaign;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.campaign.CampaignQuery;
import br.com.wdc.petshop.api.campaign.CampaignQuery.CampaignPage;
import br.com.wdc.petshop.api.impl.Codes;
import br.com.wdc.petshop.api.impl.Pages;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.domain.campaign.CampaignCriteria;
import br.com.wdc.petshop.domain.campaign.CampaignRepository;
import br.com.wdc.petshop.domain.campaign.CampaignStatus;

/** A page of the campaigns, by key, with their recipients' count and banner; of a status, when asked. */
public final class CampaignQueryImpl implements ApiImpl<CampaignQuery, CampaignPage> {

    @Override
    public CampaignPage run(CampaignQuery action, ApiContext context) {
        context.requireUser();
        var criteria = new CampaignCriteria();
        criteria.withStatus(Codes.as(CampaignStatus.class, action.status()));
        var campaigns = CampaignRepository.BEAN.get()
                .with(PetshopAmbients.of(context));
        var total = campaigns.count(criteria);
        var pages = Pages.of(action.page(), action.size(), CampaignQuery.DEFAULT_SIZE, total);
        var read = campaigns.fetch(criteria.withProjection(AuxCampaignRows.projection(false)), pages.offset(), pages
                .size());
        var banners = AuxCampaignBanners.bannersOf(read);
        var rows = read.stream()
                .map(campaign -> AuxCampaignRows.summaryOf(campaign, banners.get(campaign.id())))
                .toList();
        return new CampaignPage(rows, pages.page(), pages.totalPages(), total);
    }
}
