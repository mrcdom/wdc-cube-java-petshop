package br.com.wdc.petshop.api.impl.campaign;

import br.com.wdc.framework.api.server.ApiRegistry;
import br.com.wdc.petshop.api.campaign.CampaignAudienceCount;
import br.com.wdc.petshop.api.campaign.CampaignCreate;
import br.com.wdc.petshop.api.campaign.CampaignDelete;
import br.com.wdc.petshop.api.campaign.CampaignGet;
import br.com.wdc.petshop.api.campaign.CampaignBannerGet;
import br.com.wdc.petshop.api.campaign.CampaignQuery;
import br.com.wdc.petshop.api.campaign.CampaignUpdate;

/** The implementations of the subject {@code campaign}. */
public final class CampaignApiImpls {

    private CampaignApiImpls() {
    }

    public static ApiRegistry register(ApiRegistry registry) {
        return registry.register(CampaignQuery.CONTRACT, new CampaignQueryImpl())
                .register(CampaignBannerGet.CONTRACT, new CampaignBannerGetImpl())
                .register(CampaignGet.CONTRACT, new CampaignGetImpl())
                .register(CampaignCreate.CONTRACT, new CampaignCreateImpl())
                .register(CampaignUpdate.CONTRACT, new CampaignUpdateImpl())
                .register(CampaignDelete.CONTRACT, new CampaignDeleteImpl())
                .register(CampaignAudienceCount.CONTRACT, new CampaignAudienceCountImpl());
    }
}
