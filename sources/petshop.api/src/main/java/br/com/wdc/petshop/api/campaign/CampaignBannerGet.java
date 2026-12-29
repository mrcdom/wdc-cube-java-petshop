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

/**
 * A campaign's banner, drawn from its key and its title (an SVG), for a campaign whose banner's key names no file:
 * the demonstration's, as the TypeScript pet shop draws them. The same campaign, the same drawing.
 */
public final class CampaignBannerGet implements ApiAction<CampaignBannerGet.Outcome> {

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final Long campaignId;

    public CampaignBannerGet() {
        this(null);
    }

    private CampaignBannerGet(Long campaignId) {
        this.campaignId = campaignId;
    }

    /** The campaign. */
    public CampaignBannerGet withCampaignId(Long campaignId) {
        return new CampaignBannerGet(campaignId);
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
     * @param image the SVG
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(byte[] image, ApiTiming timing) {
    }

    /** {@code GET /campaigns/{campaignId}/banner}. */
    public static final class Contract extends ActionContract<CampaignBannerGet, byte[], Outcome> {

        private final ActionParam<Long> campaignId = path("campaignId", ParamType.LONG, "The campaign");

        private Contract() {
            super(HttpMethod.GET, "/campaigns/{campaignId}/banner", "campaign",
                    "A campaign's drawn banner (SVG)",
                    ActionAnswer.bytes(),
                    CampaignStructs.Error.CAMPAIGN_NOT_FOUND);
        }

        @Override
        protected void write(ActionRequest request, CampaignBannerGet action) {
            request.set(this.campaignId, action.campaignId());
        }

        @Override
        protected CampaignBannerGet read(ActionRequest request) {
            return new CampaignBannerGet()
                    .withCampaignId(request.get(this.campaignId));
        }

        @Override
        protected Outcome outcome(ApiReply<byte[]> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
