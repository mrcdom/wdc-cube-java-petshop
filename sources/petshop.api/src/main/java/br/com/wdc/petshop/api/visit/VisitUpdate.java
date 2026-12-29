package br.com.wdc.petshop.api.visit;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionBody;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionParam;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.framework.api.ParamType;
import br.com.wdc.petshop.api.visit.VisitStructs.VisitChanges;
import br.com.wdc.petshop.api.visit.VisitStructs.VisitRow;

/**
 * Reschedules a visit or saves its notes: only the fields given. A new start, professional or services are checked as a
 * booking's, and only a scheduled or confirmed visit moves; a new start goes into the timeline.
 */
public final class VisitUpdate implements ApiAction<VisitUpdate.Outcome> {

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final Long visitId;

    private final VisitChanges changes;

    public VisitUpdate() {
        this(null, null);
    }

    private VisitUpdate(Long visitId, VisitChanges changes) {
        this.visitId = visitId;
        this.changes = changes;
    }

    /** The visit. */
    public VisitUpdate withVisitId(Long visitId) {
        return new VisitUpdate(visitId, changes);
    }

    public Long visitId() {
        return visitId;
    }

    /** What it changes. */
    public VisitUpdate withChanges(VisitChanges changes) {
        return new VisitUpdate(visitId, changes);
    }

    public VisitChanges changes() {
        return changes;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param visit  the visit as it now stands
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(VisitRow visit, ApiTiming timing) {
    }

    /** {@code PATCH /visits/{visitId}}. */
    public static final class Contract extends ActionContract<VisitUpdate, VisitRow, Outcome> {

        private final ActionParam<Long> visitId = path("visitId", ParamType.LONG, "The visit");
        private final ActionBody<VisitChanges> changes = body(VisitChanges.CODEC, VisitChanges.class,
                "What it changes");

        private Contract() {
            super(HttpMethod.PATCH, "/visits/{visitId}", "visit",
                    "Reschedules a visit or saves its notes",
                    ActionAnswer.of(VisitRow.CODEC, VisitRow.class),
                    VisitStructs.Error.VISIT_NOT_FOUND,
                    VisitStructs.Error.MOVE_STATUS,
                    VisitStructs.Error.SERVICE_REQUIRED,
                    VisitStructs.Error.SERVICE_MISSING,
                    VisitStructs.Error.MIXED_PROFESSIONALS,
                    VisitStructs.Error.PROFESSIONAL_MISSING,
                    VisitStructs.Error.NOT_PROVIDED,
                    VisitStructs.Error.CLOSED,
                    VisitStructs.Error.OUTSIDE_HOURS,
                    VisitStructs.Error.INVALID_START,
                    VisitStructs.Error.NOT_WORKING,
                    VisitStructs.Error.OVERLAP,
                    VisitStructs.Error.INVALID_NOTES);
        }

        @Override
        protected void write(ActionRequest request, VisitUpdate action) {
            request.set(this.visitId, action.visitId());
            request.setBody(this.changes, action.changes());
        }

        @Override
        protected VisitUpdate read(ActionRequest request) {
            return new VisitUpdate()
                    .withVisitId(request.get(this.visitId))
                    .withChanges(request.body(this.changes));
        }

        @Override
        protected Outcome outcome(ApiReply<VisitRow> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
