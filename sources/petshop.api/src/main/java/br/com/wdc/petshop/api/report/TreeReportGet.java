package br.com.wdc.petshop.api.report;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionParam;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.framework.api.ParamType;
import br.com.wdc.petshop.api.report.ReportStructs.ReportNode;
import br.com.wdc.petshop.api.report.ReportStructs.ReportPeriod;
import br.com.wdc.petshop.api.report.ReportStructs.ReportTree;

/** A report's tree in a period, at the unit asked or every one of the user's. */
public final class TreeReportGet implements ApiAction<TreeReportGet.Outcome> {

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final ReportTree name;

    private final Long unitId;

    private final ReportPeriod period;

    public TreeReportGet() {
        this(null, null, null);
    }

    private TreeReportGet(ReportTree name, Long unitId, ReportPeriod period) {
        this.name = name;
        this.unitId = unitId;
        this.period = period;
    }

    /** The tree. */
    public TreeReportGet withName(ReportTree name) {
        return new TreeReportGet(name, unitId, period);
    }

    public ReportTree name() {
        return name;
    }

    /** The unit; every one of the user's when absent. */
    public TreeReportGet withUnitId(Long unitId) {
        return new TreeReportGet(name, unitId, period);
    }

    public Long unitId() {
        return unitId;
    }

    /** The period, ending today; DAYS30 when absent. */
    public TreeReportGet withPeriod(ReportPeriod period) {
        return new TreeReportGet(name, unitId, period);
    }

    public ReportPeriod period() {
        return period;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param tree   the tree
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(ReportNode tree, ApiTiming timing) {
    }

    /** {@code GET /reports/trees/{name}}. */
    public static final class Contract extends ActionContract<TreeReportGet, ReportNode, Outcome> {

        private final ActionParam<ReportTree> name = path("name", ReportTree.PARAM, "The tree");
        private final ActionParam<Long> unitId = query("unit", ParamType.LONG,
                "The unit; every one of the user's when absent").atLeast(1);
        private final ActionParam<ReportPeriod> period = query("period", ReportPeriod.PARAM,
                "The period, ending today; DAYS30 when absent");

        private Contract() {
            super(HttpMethod.GET, "/reports/trees/{name}", "report",
                    "A report's tree",
                    ActionAnswer.of(ReportNode.CODEC, ReportNode.class),
                    ReportStructs.Error.UNIT_NOT_YOURS);
        }

        @Override
        protected void write(ActionRequest request, TreeReportGet action) {
            request.set(this.name, action.name());
            request.set(this.unitId, action.unitId());
            request.set(this.period, action.period());
        }

        @Override
        protected TreeReportGet read(ActionRequest request) {
            return new TreeReportGet()
                    .withName(request.get(this.name))
                    .withUnitId(request.get(this.unitId))
                    .withPeriod(request.get(this.period));
        }

        @Override
        protected Outcome outcome(ApiReply<ReportNode> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
