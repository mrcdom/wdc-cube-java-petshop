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
import br.com.wdc.petshop.api.service.ServiceStructs.ServiceCategory;
import br.com.wdc.petshop.api.visit.VisitStructs.VisitRow;
import br.com.wdc.petshop.api.visit.VisitStructs.VisitStatus;

/** The visits of a unit in a range of days, by start, then professional; a groomer sees their own. */
public final class VisitQuery implements ApiAction<VisitQuery.Outcome> {

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final Long unitId;

    private final String from;

    private final String to;

    private final Long professionalId;

    private final ServiceCategory category;

    private final List<VisitStatus> statuses;

    public VisitQuery() {
        this(null, null, null, null, null, null);
    }

    private VisitQuery(Long unitId, String from, String to, Long professionalId, ServiceCategory category,
            List<VisitStatus> statuses) {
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

    public Long unitId() {
        return unitId;
    }

    /** The first day, YYYY-MM-DD: today when absent. */
    public VisitQuery withFrom(String from) {
        return new VisitQuery(unitId, from, to, professionalId, category, statuses);
    }

    public String from() {
        return from;
    }

    /** The last day, YYYY-MM-DD: the first when absent. */
    public VisitQuery withTo(String to) {
        return new VisitQuery(unitId, from, to, professionalId, category, statuses);
    }

    public String to() {
        return to;
    }

    /** Only the professional's. */
    public VisitQuery withProfessionalId(Long professionalId) {
        return new VisitQuery(unitId, from, to, professionalId, category, statuses);
    }

    public Long professionalId() {
        return professionalId;
    }

    /** Only those whose first service is of the category. */
    public VisitQuery withCategory(ServiceCategory category) {
        return new VisitQuery(unitId, from, to, professionalId, category, statuses);
    }

    public ServiceCategory category() {
        return category;
    }

    /** Only those in the statuses. */
    public VisitQuery withStatuses(List<VisitStatus> statuses) {
        return new VisitQuery(unitId, from, to, professionalId, category, statuses);
    }

    public List<VisitStatus> statuses() {
        return statuses;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param visits the visits
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(List<VisitRow> visits, ApiTiming timing) {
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
        private final ActionParam<ServiceCategory> category = query("category", ServiceCategory.PARAM,
                "Only those whose first service is of the category");
        private final ActionParam<List<VisitStatus>> statuses = queryList("status", VisitStatus.PARAM,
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
