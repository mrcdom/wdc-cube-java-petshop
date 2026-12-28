package br.com.wdc.petshop.api.campaign;

import java.util.Set;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionParam;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.Api;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.framework.api.ParamType;
import br.com.wdc.petshop.api.user.UserStructs.Profile;

/** Deletes a campaign not sent (profile MANAGER), with its recipients. */
public final class CampaignDelete implements ApiAction<CampaignDelete.Outcome> {

    /** Who may carry it out. */
    public static final Set<String> ROLES = Profile.roles(CampaignStructs.WRITERS);

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final Long campaignId;

    public CampaignDelete() {
        this(null);
    }

    private CampaignDelete(Long campaignId) {
        this.campaignId = campaignId;
    }

    /** The campaign. */
    public CampaignDelete withCampaignId(Long campaignId) {
        return new CampaignDelete(campaignId);
    }

    public Long campaignId() {
        return campaignId;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers: no body.
     *
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(ApiTiming timing) {
    }

    /** {@code DELETE /campaigns/{campaignId}}. */
    public static final class Contract extends ActionContract<CampaignDelete, Void, Outcome> {

        private final ActionParam<Long> campaignId = path("campaignId", ParamType.LONG, "The campaign");

        private Contract() {
            super(HttpMethod.DELETE, "/campaigns/{campaignId}", "campaign",
                    "Deletes a campaign (profile MANAGER)",
                    ActionAnswer.none(),
                    Api.Error.FORBIDDEN,
                    CampaignStructs.Error.CAMPAIGN_NOT_FOUND,
                    CampaignStructs.Error.SENT_DELETE);
        }

        @Override
        protected void write(ActionRequest request, CampaignDelete action) {
            request.set(this.campaignId, action.campaignId());
        }

        @Override
        protected CampaignDelete read(ActionRequest request) {
            return new CampaignDelete()
                    .withCampaignId(request.get(this.campaignId));
        }

        @Override
        protected Outcome outcome(ApiReply<Void> reply) {
            return new Outcome(reply.timing());
        }
    }
}
