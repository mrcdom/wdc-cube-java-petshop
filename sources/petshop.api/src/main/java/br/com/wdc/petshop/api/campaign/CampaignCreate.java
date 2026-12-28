package br.com.wdc.petshop.api.campaign;

import java.util.Set;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionBody;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.Api;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.petshop.api.campaign.CampaignStructs.CampaignFields;
import br.com.wdc.petshop.api.campaign.CampaignStructs.CampaignRow;
import br.com.wdc.petshop.api.user.UserStructs.Profile;

/** Registers a campaign (profile MANAGER): a draft, or scheduled with its audience's recipients fixed. */
public final class CampaignCreate implements ApiAction<CampaignCreate.Outcome> {

    /** Who may carry it out. */
    public static final Set<String> ROLES = Profile.roles(CampaignStructs.WRITERS);

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final CampaignFields fields;

    public CampaignCreate() {
        this(null);
    }

    private CampaignCreate(CampaignFields fields) {
        this.fields = fields;
    }

    /** What the save writes. */
    public CampaignCreate withFields(CampaignFields fields) {
        return new CampaignCreate(fields);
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
     * @param campaign the campaign registered
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(CampaignRow campaign, ApiTiming timing) {
    }

    /** {@code POST /campaigns}. */
    public static final class Contract extends ActionContract<CampaignCreate, CampaignRow, Outcome> {

        private final ActionBody<CampaignFields> fields = body(CampaignFields.CODEC, CampaignFields.class,
                "What the save writes");

        private Contract() {
            super(HttpMethod.POST, "/campaigns", "campaign",
                    "Registers a campaign (profile MANAGER)",
                    ActionAnswer.of(CampaignRow.CODEC, CampaignRow.class),
                    Api.Error.FORBIDDEN,
                    CampaignStructs.Error.INVALID_TITLE,
                    CampaignStructs.Error.INVALID_STATUS,
                    CampaignStructs.Error.INVALID_CONTENT,
                    CampaignStructs.Error.INVALID_AUDIENCE,
                    CampaignStructs.Error.BANNER_MISSING);
        }

        @Override
        protected void write(ActionRequest request, CampaignCreate action) {
            request.setBody(this.fields, action.fields());
        }

        @Override
        protected CampaignCreate read(ActionRequest request) {
            return new CampaignCreate()
                    .withFields(request.body(this.fields));
        }

        @Override
        protected Outcome outcome(ApiReply<CampaignRow> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
