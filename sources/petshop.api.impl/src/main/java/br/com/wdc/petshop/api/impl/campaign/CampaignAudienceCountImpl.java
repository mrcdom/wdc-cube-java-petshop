package br.com.wdc.petshop.api.impl.campaign;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.petshop.api.campaign.CampaignAudienceCount;
import br.com.wdc.petshop.api.campaign.CampaignAudienceCount.AudiencePreview;
import br.com.wdc.petshop.api.campaign.CampaignStructs;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.impl.customer.AuxCustomerRows;

/** The customers an audience reaches: how many, and the first of them. */
public final class CampaignAudienceCountImpl implements ApiCall<CampaignAudienceCount, AudiencePreview> {

    private final ApiContext context;

    private final Repos repos;

    CampaignAudienceCountImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public AudiencePreview run(CampaignAudienceCount action) {
        this.context.requireUser();
        var audience = new AuxAudienceReader(this.repos).read(action.audience());
        var customers = new AuxAudienceResolver(this.repos);
        var sample = customers.first(audience, AuxCustomerRows.projection(), CampaignStructs.SAMPLE)
                .stream()
                .map(AuxCustomerRows::rowOf)
                .toList();
        return new AudiencePreview(customers.count(audience), sample);
    }
}
