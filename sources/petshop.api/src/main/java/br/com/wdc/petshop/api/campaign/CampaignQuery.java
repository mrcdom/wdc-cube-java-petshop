package br.com.wdc.petshop.api.campaign;

import java.util.List;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionParam;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.petshop.api.campaign.CampaignStructs.CampaignStatus;
import br.com.wdc.petshop.api.campaign.CampaignStructs.CampaignSummary;

/** The campaigns, by key; of a status, when asked. */
public final class CampaignQuery implements ApiAction<CampaignQuery.Outcome> {

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final CampaignStatus status;

    public CampaignQuery() {
        this(null);
    }

    private CampaignQuery(CampaignStatus status) {
        this.status = status;
    }

    /** Only those of the status. */
    public CampaignQuery withStatus(CampaignStatus status) {
        return new CampaignQuery(status);
    }

    public CampaignStatus status() {
        return status;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param campaigns the campaigns
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(List<CampaignSummary> campaigns, ApiTiming timing) {
    }

    /** {@code GET /campaigns}. */
    public static final class Contract extends ActionContract<CampaignQuery, List<CampaignSummary>, Outcome> {

        private final ActionParam<CampaignStatus> status = query("status", CampaignStatus.PARAM,
                "Only those of the status");

        private Contract() {
            super(HttpMethod.GET, "/campaigns", "campaign",
                    "The campaigns",
                    ActionAnswer.listOf(CampaignSummary.CODEC, CampaignSummary.class));
        }

        @Override
        protected void write(ActionRequest request, CampaignQuery action) {
            request.set(this.status, action.status());
        }

        @Override
        protected CampaignQuery read(ActionRequest request) {
            return new CampaignQuery()
                    .withStatus(request.get(this.status));
        }

        @Override
        protected Outcome outcome(ApiReply<List<CampaignSummary>> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
