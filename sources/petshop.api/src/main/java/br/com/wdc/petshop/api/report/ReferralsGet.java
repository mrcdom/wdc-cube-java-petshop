package br.com.wdc.petshop.api.report;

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
import io.swagger.v3.oas.annotations.media.Schema;

/** Who referred whom, among the customers of the unit asked or of every one of the user's. */
public final class ReferralsGet implements ApiAction<ReferralsGet.Outcome> {

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    /** The fewest customers of a network the graph shows: the loose pairs say nothing the list does not. */
    public static final int SMALLEST = 3;

    /** The most customers the graph shows, the largest networks first. */
    public static final int MOST = 70;

    /** How many of those who referred the most the list names. */
    public static final int TOP = 5;

    private final Long unitId;

    public ReferralsGet() {
        this(null);
    }

    private ReferralsGet(Long unitId) {
        this.unitId = unitId;
    }

    /** The unit; every one of the user's when absent. */
    public ReferralsGet withUnitId(Long unitId) {
        return new ReferralsGet(unitId);
    }

    public Long unitId() {
        return unitId;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param graph  the network
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(ReferralGraph graph, ApiTiming timing) {
    }

    /**
     * Who referred whom: the networks of {@link #SMALLEST} customers or more, the largest first, up to {@link #MOST}
     * customers; those who referred the most; and the counts of the whole network
     *
     * @param nodes       the customers of the networks shown
     * @param links       the referrals among them
     * @param top         the {@link #TOP} who referred the most, of the whole network
     * @param linkCount   the referrals of the whole network
     * @param peopleCount the customers of the whole network, who referred or were referred
     */
    @Schema(description = "Who referred whom")
    @JsonRecord
    public record ReferralGraph(
            @Schema(description = "The customers of the networks shown") List<ReferralNode> nodes,
            @Schema(description = "The referrals among them") List<Link> links,
            @Schema(description = "Those who referred the most, of the whole network") List<ReferralNode> top,
            @Schema(description = "The referrals of the whole network") Long linkCount,
            @Schema(description = "The customers of the whole network") Long peopleCount) {

        public static final JsonCodec<ReferralGraph> CODEC = ReferralsGetReferralGraphCodec.INSTANCE;
    }

    /**
     * A customer in the referrals' network
     *
     * @param id        the customer
     * @param name      their name
     * @param unitId    their unit
     * @param referrals how many they referred
     */
    @Schema(description = "A customer in the referrals' network")
    @JsonRecord
    public record ReferralNode(
            @Schema(description = "The customer") Long id,
            @Schema(description = "Their name") String name,
            @Schema(description = "Their unit") Long unitId,
            @Schema(description = "How many they referred") Long referrals) {

        public static final JsonCodec<ReferralNode> CODEC = ReferralsGetReferralNodeCodec.INSTANCE;
    }

    /**
     * Who referred whom
     *
     * @param source who referred
     * @param target who was referred
     */
    @Schema(description = "Who referred whom")
    @JsonRecord
    public record Link(
            @Schema(description = "Who referred") Long source,
            @Schema(description = "Who was referred") Long target) {

        public static final JsonCodec<Link> CODEC = ReferralsGetLinkCodec.INSTANCE;
    }

    /** {@code GET /reports/referrals}. */
    public static final class Contract extends ActionContract<ReferralsGet, ReferralGraph, Outcome> {

        private final ActionParam<Long> unitId = query("unit", ParamType.LONG,
                "The unit; every one of the user's when absent").atLeast(1);

        private Contract() {
            super(HttpMethod.GET, "/reports/referrals", "report",
                    "The referrals' network",
                    ActionAnswer.of(ReferralGraph.CODEC, ReferralGraph.class),
                    ReportStructs.Error.UNIT_NOT_YOURS);
        }

        @Override
        protected void write(ActionRequest request, ReferralsGet action) {
            request.set(this.unitId, action.unitId());
        }

        @Override
        protected ReferralsGet read(ActionRequest request) {
            return new ReferralsGet().withUnitId(request.get(this.unitId));
        }

        @Override
        protected Outcome outcome(ApiReply<ReferralGraph> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
