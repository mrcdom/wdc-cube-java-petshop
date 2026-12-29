package br.com.wdc.petshop.api.impl.campaign;

import java.util.Objects;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.petshop.api.campaign.CampaignQuery;
import br.com.wdc.petshop.api.campaign.CampaignQuery.CampaignPage;
import br.com.wdc.petshop.api.impl.Codes;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.domain.campaign.CampaignCriteria;
import br.com.wdc.petshop.domain.campaign.CampaignStatus;

/** A page of the campaigns, by key, with their recipients' count and banner; of a status, when asked. */
public final class CampaignQueryImpl implements ApiCall<CampaignQuery, CampaignPage> {

    private final ApiContext context;

    private final Repos repos;

    CampaignQueryImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public CampaignPage run(CampaignQuery action) {
        this.context.requireUser();
        var criteria = new CampaignCriteria();
        criteria.withStatus(Codes.as(CampaignStatus.class, action.status()));
        var campaigns = this.repos.campaigns();
        // past the last page, the last
        var asked = Objects.requireNonNullElse(action.page(), 0);
        var size = Objects.requireNonNullElse(action.size(), CampaignQuery.DEFAULT_SIZE);
        var page = campaigns.fetchPage(criteria.withProjection(AuxCampaignRows.projection(false)), asked, size);
        var read = page.items();
        var banners = AuxCampaignBanners.bannersOf(this.repos, read);
        var rows = read.stream()
                .map(campaign -> AuxCampaignRows.summaryOf(campaign, banners.get(campaign.id())))
                .toList();
        return new CampaignPage(rows, page.page(), page.totalPages(), page.totalItems());
    }
}
