package br.com.wdc.petshop.api.campaign;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionParam;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.framework.api.ParamType;
import br.com.wdc.petshop.api.campaign.CampaignStructs.CampaignRow;

/** A campaign, with its content. */
public final class CampaignGet implements ApiAction<CampaignGet.Outcome> {

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final Long campaignId;

    public CampaignGet() {
        this(null);
    }

    private CampaignGet(Long campaignId) {
        this.campaignId = campaignId;
    }

    /** The campaign. */
    public CampaignGet withCampaignId(Long campaignId) {
        return new CampaignGet(campaignId);
    }

    public Long campaignId() {
        return campaignId;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param campaign the campaign
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(CampaignRow campaign, ApiTiming timing) {
    }

    /** {@code GET /campaigns/{campaignId}}. */
    public static final class Contract extends ActionContract<CampaignGet, CampaignRow, Outcome> {

        private final ActionParam<Long> campaignId = path("campaignId", ParamType.LONG, "The campaign");

        private Contract() {
            super(HttpMethod.GET, "/campaigns/{campaignId}", "campaign",
                    "A campaign",
                    ActionAnswer.of(CampaignRow.CODEC, CampaignRow.class),
                    CampaignStructs.Error.CAMPAIGN_NOT_FOUND);
        }

        @Override
        protected void write(ActionRequest request, CampaignGet action) {
            request.set(this.campaignId, action.campaignId());
        }

        @Override
        protected CampaignGet read(ActionRequest request) {
            return new CampaignGet()
                    .withCampaignId(request.get(this.campaignId));
        }

        @Override
        protected Outcome outcome(ApiReply<CampaignRow> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
