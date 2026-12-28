package br.com.wdc.petshop.api.campaign;

import java.util.List;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionBody;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionParam;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.Codecs;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.framework.api.JsonCodec;
import br.com.wdc.framework.api.ParamType;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectInput;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectOutput;
import br.com.wdc.petshop.api.customer.CustomerStructs.CustomerRow;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * The customers an audience reaches: how many, and a sample of them; the campaign's own audience when none is
 * given.
 */
public final class CampaignAudience implements ApiAction<CampaignAudience.Outcome> {

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final Long campaignId;

    private final AudienceFilter filter;

    public CampaignAudience() {
        this(null, null);
    }

    private CampaignAudience(Long campaignId, AudienceFilter filter) {
        this.campaignId = campaignId;
        this.filter = filter;
    }

    /** The campaign. */
    public CampaignAudience withCampaignId(Long campaignId) {
        return new CampaignAudience(campaignId, filter);
    }

    public Long campaignId() {
        return campaignId;
    }

    /** The audience to count. */
    public CampaignAudience withFilter(AudienceFilter filter) {
        return new CampaignAudience(campaignId, filter);
    }

    public AudienceFilter filter() {
        return filter;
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
     * An audience to count
     *
     * @param audienceFilter the filter; null: the campaign's own
     */
    @Schema(description = "An audience to count")
    public record AudienceFilter(
            @Schema(description = "The filter; null: the campaign's own") String audienceFilter) {

        public static final JsonCodec<AudienceFilter> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, AudienceFilter value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("audienceFilter");
                Codecs.STRING.write(out, value.audienceFilter);
                out.endObject();
            }

            @Override
            public AudienceFilter read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                String audienceFilter = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "audienceFilter" -> audienceFilter = Codecs.STRING.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new AudienceFilter(audienceFilter);
            }
        };
    }

    /**
     * How many customers an audience reaches, and the first of them
     *
     * @param audienceFilter the filter counted
     * @param total the customers it reaches
     * @param sample the first SAMPLE of them, by key
     */
    @Schema(description = "How many customers an audience reaches, and the first of them")
    public record AudiencePreview(
            @Schema(description = "The filter counted") String audienceFilter,
            @Schema(description = "The customers it reaches") Integer total,
            @Schema(description = "The first SAMPLE of them, by key") List<CustomerRow> sample) {

        public static final JsonCodec<AudiencePreview> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, AudiencePreview value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("audienceFilter");
                Codecs.STRING.write(out, value.audienceFilter);
                out.name("total");
                Codecs.INT.write(out, value.total);
                out.name("sample");
                Codecs.listOf(CustomerRow.CODEC).write(out, value.sample);
                out.endObject();
            }

            @Override
            public AudiencePreview read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                String audienceFilter = null;
                Integer total = null;
                List<CustomerRow> sample = List.of();
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "audienceFilter" -> audienceFilter = Codecs.STRING.read(in);
                    case "total" -> total = Codecs.INT.read(in);
                    case "sample" -> sample = Codecs.listOf(CustomerRow.CODEC).read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new AudiencePreview(audienceFilter, total, sample);
            }
        };
    }

    /** {@code POST /campaigns/{campaignId}/audience}. */
    public static final class Contract extends ActionContract<CampaignAudience, AudiencePreview, Outcome> {

        private final ActionParam<Long> campaignId = path("campaignId", ParamType.LONG, "The campaign");
        private final ActionBody<AudienceFilter> filter = body(AudienceFilter.CODEC, AudienceFilter.class,
                "The audience to count");

        private Contract() {
            super(HttpMethod.POST, "/campaigns/{campaignId}/audience", "campaign",
                    "The customers an audience reaches",
                    ActionAnswer.of(AudiencePreview.CODEC, AudiencePreview.class),
                    CampaignStructs.Error.CAMPAIGN_NOT_FOUND,
                    CampaignStructs.Error.INVALID_CONTENT);
        }

        @Override
        protected void write(ActionRequest request, CampaignAudience action) {
            request.set(this.campaignId, action.campaignId());
            request.setBody(this.filter, action.filter());
        }

        @Override
        protected CampaignAudience read(ActionRequest request) {
            return new CampaignAudience()
                    .withCampaignId(request.get(this.campaignId))
                    .withFilter(request.body(this.filter));
        }

        @Override
        protected Outcome outcome(ApiReply<AudiencePreview> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
