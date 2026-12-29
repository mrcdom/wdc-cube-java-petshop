package br.com.wdc.petshop.api.campaign;

import java.util.Set;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionBody;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionParam;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.Api;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.framework.api.ParamType;
import br.com.wdc.petshop.api.campaign.CampaignStructs.CampaignFields;
import br.com.wdc.petshop.api.campaign.CampaignStructs.CampaignRow;
import br.com.wdc.petshop.api.user.UserStructs.Profile;

/** Saves a campaign not sent (profile MANAGER): every field; scheduled, its audience's recipients fixed again. */
public final class CampaignUpdate implements ApiAction<CampaignUpdate.Outcome> {

    /** Who may carry it out. */
    public static final Set<String> ROLES = Profile.roles(CampaignStructs.WRITERS);

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final Long campaignId;

    private final CampaignFields fields;

    public CampaignUpdate() {
        this(null, null);
    }

    private CampaignUpdate(Long campaignId, CampaignFields fields) {
        this.campaignId = campaignId;
        this.fields = fields;
    }

    /** The campaign. */
    public CampaignUpdate withCampaignId(Long campaignId) {
        return new CampaignUpdate(campaignId, fields);
    }

    public Long campaignId() {
        return campaignId;
    }

    /** What the save writes. */
    public CampaignUpdate withFields(CampaignFields fields) {
        return new CampaignUpdate(campaignId, fields);
    }

    public CampaignFields fields() {
        return fields;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param campaign the campaign as it now stands
     * @param timing   how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(CampaignRow campaign, ApiTiming timing) {
    }

    /** {@code PUT /campaigns/{campaignId}}. */
    public static final class Contract extends ActionContract<CampaignUpdate, CampaignRow, Outcome> {

        private final ActionParam<Long> campaignId = path("campaignId", ParamType.LONG, "The campaign");
        private final ActionBody<CampaignFields> fields = body(CampaignFields.CODEC, CampaignFields.class,
                "What the save writes");

        private Contract() {
            super(HttpMethod.PUT, "/campaigns/{campaignId}", "campaign",
                    "Saves a campaign (profile MANAGER)",
                    ActionAnswer.of(CampaignRow.CODEC, CampaignRow.class),
                    Api.Error.FORBIDDEN,
                    CampaignStructs.Error.CAMPAIGN_NOT_FOUND,
                    CampaignStructs.Error.SENT_READ_ONLY,
                    CampaignStructs.Error.INVALID_TITLE,
                    CampaignStructs.Error.INVALID_STATUS,
                    CampaignStructs.Error.INVALID_CONTENT,
                    CampaignStructs.Error.INVALID_AUDIENCE,
                    CampaignStructs.Error.BANNER_MISSING);
        }

        @Override
        protected void write(ActionRequest request, CampaignUpdate action) {
            request.set(this.campaignId, action.campaignId());
            request.setBody(this.fields, action.fields());
        }

        @Override
        protected CampaignUpdate read(ActionRequest request) {
            return new CampaignUpdate()
                    .withCampaignId(request.get(this.campaignId))
                    .withFields(request.body(this.fields));
        }

        @Override
        protected Outcome outcome(ApiReply<CampaignRow> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
