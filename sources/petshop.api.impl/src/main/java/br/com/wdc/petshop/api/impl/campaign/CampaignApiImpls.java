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
        return registry.register(CampaignQuery.CONTRACT, CampaignQueryImpl::new)
                .register(CampaignBannerGet.CONTRACT, CampaignBannerGetImpl::new)
                .register(CampaignGet.CONTRACT, CampaignGetImpl::new)
                .register(CampaignCreate.CONTRACT, CampaignCreateImpl::new)
                .register(CampaignUpdate.CONTRACT, CampaignUpdateImpl::new)
                .register(CampaignDelete.CONTRACT, CampaignDeleteImpl::new)
                .register(CampaignAudienceCount.CONTRACT, CampaignAudienceCountImpl::new);
    }
}
