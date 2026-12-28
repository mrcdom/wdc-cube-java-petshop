package br.com.wdc.petshop.api.visit;

import java.util.List;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionParam;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.framework.api.ParamType;
import br.com.wdc.petshop.api.visit.VisitStructs.VisitRow;

/** The visits of a unit in a range of days, by start, then professional; a groomer sees their own. */
public final class VisitQuery implements ApiAction<VisitQuery.Outcome> {

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    /**
     * What it answers.
     *
     * @param visits the visits
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(List<VisitRow> visits, ApiTiming timing) {
    }

    private final Long unitId;

    private final String from;

    private final String to;

    private final Long professionalId;

    private final String category;

    private final List<String> statuses;

    public VisitQuery() {
        this(null, null, null, null, null, null);
    }

    private VisitQuery(Long unitId, String from, String to, Long professionalId, String category,
            List<String> statuses) {
        this.unitId = unitId;
        this.from = from;
        this.to = to;
        this.professionalId = professionalId;
        this.category = category;
        this.statuses = statuses;
    }

    /** The unit: the user's first when absent. */
    public VisitQuery withUnitId(Long unitId) {
        return new VisitQuery(unitId, from, to, professionalId, category, statuses);
    }

    /** The first day, YYYY-MM-DD: today when absent. */
    public VisitQuery withFrom(String from) {
        return new VisitQuery(unitId, from, to, professionalId, category, statuses);
    }

    /** The last day, YYYY-MM-DD: the first when absent. */
    public VisitQuery withTo(String to) {
        return new VisitQuery(unitId, from, to, professionalId, category, statuses);
    }

    /** Only the professional's. */
    public VisitQuery withProfessionalId(Long professionalId) {
        return new VisitQuery(unitId, from, to, professionalId, category, statuses);
    }

    /** Only those whose first service is of the category. */
    public VisitQuery withCategory(String category) {
        return new VisitQuery(unitId, from, to, professionalId, category, statuses);
    }

    /** Only those in the statuses. */
    public VisitQuery withStatuses(List<String> statuses) {
        return new VisitQuery(unitId, from, to, professionalId, category, statuses);
    }

    public Long unitId() {
        return unitId;
    }

    public String from() {
        return from;
    }

    public String to() {
        return to;
    }

    public Long professionalId() {
        return professionalId;
    }

    public String category() {
        return category;
    }

    public List<String> statuses() {
        return statuses;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /** {@code GET /visits}. */
    public static final class Contract extends ActionContract<VisitQuery, List<VisitRow>, Outcome> {

        private final ActionParam<Long> unitId = query("unit", ParamType.LONG,
                "The unit: the user's first when absent").atLeast(1);
        private final ActionParam<String> from = query("from", ParamType.STRING,
                "The first day, YYYY-MM-DD: today when absent");
        private final ActionParam<String> to = query("to", ParamType.STRING,
                "The last day, YYYY-MM-DD: the first when absent");
        private final ActionParam<Long> professionalId = query("professional", ParamType.LONG,
                "Only the professional's").atLeast(1);
        private final ActionParam<String> category = query("category", ParamType.STRING,
                "Only those whose first service is of the category");
        private final ActionParam<List<String>> statuses = queryList("status", ParamType.STRING,
                "Only those in the statuses");

        private Contract() {
            super(HttpMethod.GET, "/visits", "visit",
                    "The visits of a unit in a range of days",
                    ActionAnswer.listOf(VisitRow.CODEC, VisitRow.class),
                    VisitStructs.Error.UNIT_NOT_YOURS,
                    VisitStructs.Error.RANGE_ORDER,
                    VisitStructs.Error.RANGE_MAX);
        }

        @Override
        protected void write(ActionRequest request, VisitQuery action) {
            request.set(this.unitId, action.unitId());
            request.set(this.from, action.from());
            request.set(this.to, action.to());
            request.set(this.professionalId, action.professionalId());
            request.set(this.category, action.category());
            request.set(this.statuses, action.statuses());
        }

        @Override
        protected VisitQuery read(ActionRequest request) {
            return new VisitQuery()
                    .withUnitId(request.get(this.unitId))
                    .withFrom(request.get(this.from))
                    .withTo(request.get(this.to))
                    .withProfessionalId(request.get(this.professionalId))
                    .withCategory(request.get(this.category))
                    .withStatuses(request.get(this.statuses));
        }

        @Override
        protected Outcome outcome(ApiReply<List<VisitRow>> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
