package br.com.wdc.petshop.api.impl.campaign;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.petshop.api.campaign.CampaignStructs;
import br.com.wdc.petshop.api.campaign.CampaignStructs.CampaignRow;
import br.com.wdc.petshop.api.campaign.CampaignUpdate;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.domain.campaign.Campaign;
import br.com.wdc.petshop.domain.campaign.CampaignStatus;

/** Saves a campaign not sent: every field, its recipients fixed again when scheduled (and none for a draft). */
public final class CampaignUpdateImpl implements ApiCall<CampaignUpdate, CampaignRow> {

    private final ApiContext context;

    private final Repos repos;

    CampaignUpdateImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public CampaignRow run(CampaignUpdate action) {
        this.context.requireRole(CampaignUpdate.ROLES);
        var campaigns = this.repos.campaigns();
        var lookup = new AuxCampaignLookup(this.repos);
        var stored = lookup.find(action.campaignId(), AuxCampaignRows.recordProjection());
        if (stored.status() == CampaignStatus.SENT) {
            throw new ApiException(CampaignStructs.Error.SENT_READ_ONLY);
        }
        var reader = new AuxCampaignFieldsReader(this.repos);
        var changed = reader.read(action.fields(), new Campaign().withId(stored.id()),
                AuxCampaignBanners.keyOf(stored));
        campaigns.update(changed, stored, AuxCampaignRows.recordProjection());
        reader.writeRecipients(changed);
        return lookup.row(stored.id());
    }
}
