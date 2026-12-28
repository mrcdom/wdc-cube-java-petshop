package br.com.wdc.petshop.api.impl.campaign;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.campaign.CampaignAudience;
import br.com.wdc.petshop.api.campaign.CampaignAudience.AudiencePreview;
import br.com.wdc.petshop.api.campaign.CampaignStructs;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.impl.customer.AuxCustomerRows;
import br.com.wdc.petshop.domain.customer.CustomerCriteria;
import br.com.wdc.petshop.domain.customer.CustomerRepository;

/** The customers an audience reaches (the campaign's own when none is given): how many, and the first of them. */
public final class CampaignAudienceImpl implements ApiImpl<CampaignAudience, AudiencePreview> {

    @Override
    public AudiencePreview run(CampaignAudience action, ApiContext context) {
        context.requireUser();
        var ambient = PetshopAmbients.of(context);
        var campaign = new AuxCampaignLookup(ambient).row(action.campaignId());
        var asked = action.filter() == null ? null
                : action.filter()
                        .audienceFilter();
        var filter = asked != null ? asked.strip() : campaign.audienceFilter();
        if (filter != null && filter.length() > AuxAudienceResolver.MAX_FILTER) {
            throw new ApiException(CampaignStructs.Error.INVALID_CONTENT);
        }
        var ids = new AuxAudienceResolver(ambient).customersOf(filter);
        var first = ids.subList(0, Math.min(ids.size(), CampaignStructs.SAMPLE));
        var sample = first.isEmpty() ? java.util.List.<br.com.wdc.petshop.api.customer.CustomerStructs.CustomerRow>of()
                : CustomerRepository.BEAN.get()
                        .with(ambient)
                        .fetch(new CustomerCriteria().customerId()
                                .in(first)
                                .withProjection(AuxCustomerRows.projection()), 0, CampaignStructs.SAMPLE)
                        .stream()
                        .map(AuxCustomerRows::rowOf)
                        .toList();
        return new AudiencePreview(filter, ids.size(), sample);
    }
}
