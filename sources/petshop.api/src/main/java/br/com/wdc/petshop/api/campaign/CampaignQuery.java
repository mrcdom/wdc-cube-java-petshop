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
import br.com.wdc.framework.api.JsonCodec;
import br.com.wdc.framework.api.JsonRecord;
import br.com.wdc.framework.api.ParamType;
import br.com.wdc.petshop.api.campaign.CampaignStructs.CampaignStatus;
import br.com.wdc.petshop.api.campaign.CampaignStructs.CampaignSummary;
import io.swagger.v3.oas.annotations.media.Schema;

/** A page of campaigns, by key; of a status, when asked. */
public final class CampaignQuery implements ApiAction<CampaignQuery.Outcome> {

    /** How many rows a page has when the request does not say. */
    public static final int DEFAULT_SIZE = 25;

    /** The most rows a page has. */
    public static final int MAX_SIZE = 100;

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final CampaignStatus status;

    private final Integer page;

    private final Integer size;

    public CampaignQuery() {
        this(null, null, null);
    }

    private CampaignQuery(CampaignStatus status, Integer page, Integer size) {
        this.status = status;
        this.page = page;
        this.size = size;
    }

    /** Only those of the status. */
    public CampaignQuery withStatus(CampaignStatus status) {
        return new CampaignQuery(status, page, size);
    }

    public CampaignStatus status() {
        return status;
    }

    /** The page, from 0; past the last, the last; 0 when absent. */
    public CampaignQuery withPage(Integer page) {
        return new CampaignQuery(status, page, size);
    }

    public Integer page() {
        return page;
    }

    /** How many rows a page has, 1 to 100; 25 when absent. */
    public CampaignQuery withSize(Integer size) {
        return new CampaignQuery(status, page, size);
    }

    public Integer size() {
        return size;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param page   the page of campaigns
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(CampaignPage page, ApiTiming timing) {
    }

    /**
     * A page of campaigns
     *
     * @param items      the campaigns of the page
     * @param page       the page, from 0
     * @param totalPages how many pages there are
     * @param totalItems how many campaigns there are
     */
    @Schema(description = "A page of campaigns")
    @JsonRecord
    public record CampaignPage(
            @Schema(description = "The campaigns of the page") List<CampaignSummary> items,
            @Schema(description = "The page, from 0") Integer page,
            @Schema(description = "How many pages there are") Integer totalPages,
            @Schema(description = "How many campaigns there are") Integer totalItems) {

        public static final JsonCodec<CampaignPage> CODEC = CampaignQueryCampaignPageCodec.INSTANCE;
    }

    /** {@code GET /campaigns}. */
    public static final class Contract extends ActionContract<CampaignQuery, CampaignPage, Outcome> {

        private final ActionParam<CampaignStatus> status = query("status", CampaignStatus.PARAM,
                "Only those of the status");

        private final ActionParam<Integer> page = query("page", ParamType.INT,
                "The page, from 0; past the last, the last; 0 when absent").atLeast(0);

        private final ActionParam<Integer> size = query("size", ParamType.INT,
                "How many rows a page has, 1 to 100; 25 when absent")
                        .atLeast(1)
                        .atMost(MAX_SIZE);

        private Contract() {
            super(HttpMethod.GET, "/campaigns", "campaign",
                    "A page of campaigns",
                    ActionAnswer.of(CampaignPage.CODEC, CampaignPage.class));
        }

        @Override
        protected void write(ActionRequest request, CampaignQuery action) {
            request.set(this.status, action.status());
            request.set(this.page, action.page());
            request.set(this.size, action.size());
        }

        @Override
        protected CampaignQuery read(ActionRequest request) {
            return new CampaignQuery()
                    .withStatus(request.get(this.status))
                    .withPage(request.get(this.page))
                    .withSize(request.get(this.size));
        }

        @Override
        protected Outcome outcome(ApiReply<CampaignPage> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
