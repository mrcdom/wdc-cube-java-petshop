package br.com.wdc.petshop.api.campaign;

import java.util.List;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionBody;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.framework.api.JsonCodec;
import br.com.wdc.framework.api.JsonRecord;
import br.com.wdc.petshop.api.campaign.CampaignStructs.Audience;
import br.com.wdc.petshop.api.customer.CustomerStructs.CustomerRow;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * The customers an audience reaches: how many, and a sample of them. Of no campaign: a draft's, a scheduled one's, or
 * one not saved yet.
 */
public final class CampaignAudienceCount implements ApiAction<CampaignAudienceCount.Outcome> {

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final Audience audience;

    public CampaignAudienceCount() {
        this(null);
    }

    private CampaignAudienceCount(Audience audience) {
        this.audience = audience;
    }

    /** The audience to count. */
    public CampaignAudienceCount withAudience(Audience audience) {
        return new CampaignAudienceCount(audience);
    }

    public Audience audience() {
        return audience;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param preview the audience
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(AudiencePreview preview, ApiTiming timing) {
    }

    /**
     * How many customers an audience reaches, and the first of them
     *
     * @param total the customers it reaches
     * @param sample the first SAMPLE of them, by key
     */
    @Schema(description = "How many customers an audience reaches, and the first of them")
    @JsonRecord
    public record AudiencePreview(
            @Schema(description = "The customers it reaches") Integer total,
            @Schema(description = "The first SAMPLE of them, by key") List<CustomerRow> sample) {

        public static final JsonCodec<AudiencePreview> CODEC = CampaignAudienceCountAudiencePreviewCodec.INSTANCE;
    }

    /** {@code POST /campaigns/audience}. */
    public static final class Contract extends ActionContract<CampaignAudienceCount, AudiencePreview, Outcome> {

        private final ActionBody<Audience> audience = body(Audience.CODEC, Audience.class, "The audience to count");

        private Contract() {
            super(HttpMethod.POST, "/campaigns/audience", "campaign",
                    "The customers an audience reaches",
                    ActionAnswer.of(AudiencePreview.CODEC, AudiencePreview.class),
                    CampaignStructs.Error.INVALID_AUDIENCE);
        }

        @Override
        protected void write(ActionRequest request, CampaignAudienceCount action) {
            request.setBody(this.audience, action.audience());
        }

        @Override
        protected CampaignAudienceCount read(ActionRequest request) {
            return new CampaignAudienceCount()
                    .withAudience(request.body(this.audience));
        }

        @Override
        protected Outcome outcome(ApiReply<AudiencePreview> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
