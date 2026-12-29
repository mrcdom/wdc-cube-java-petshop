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
import br.com.wdc.petshop.api.visit.VisitStructs.VisitEventFields;
import br.com.wdc.petshop.api.visit.VisitStructs.VisitRow;

/** Moves a visit to another status, as its status machine allows, recording it in the timeline. */
public final class VisitEventCreate implements ApiAction<VisitEventCreate.Outcome> {

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final Long visitId;

    private final VisitEventFields event;

    public VisitEventCreate() {
        this(null, null);
    }

    private VisitEventCreate(Long visitId, VisitEventFields event) {
        this.visitId = visitId;
        this.event = event;
    }

    /** The visit. */
    public VisitEventCreate withVisitId(Long visitId) {
        return new VisitEventCreate(visitId, event);
    }

    public Long visitId() {
        return visitId;
    }

    /** The new status and its note. */
    public VisitEventCreate withEvent(VisitEventFields event) {
        return new VisitEventCreate(visitId, event);
    }

    public VisitEventFields event() {
        return event;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param visit  the visit in its new status
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(VisitRow visit, ApiTiming timing) {
    }

    /** {@code POST /visits/{visitId}/events}. */
    public static final class Contract extends ActionContract<VisitEventCreate, VisitRow, Outcome> {

        private final ActionParam<Long> visitId = path("visitId", ParamType.LONG, "The visit");
        private final ActionBody<VisitEventFields> event = body(VisitEventFields.CODEC, VisitEventFields.class,
                "The new status and its note");

        private Contract() {
            super(HttpMethod.POST, "/visits/{visitId}/events", "visit",
                    "Moves a visit to another status",
                    ActionAnswer.of(VisitRow.CODEC, VisitRow.class),
                    VisitStructs.Error.VISIT_NOT_FOUND,
                    VisitStructs.Error.INVALID_STATUS,
                    VisitStructs.Error.TRANSITION,
                    VisitStructs.Error.INVALID_NOTES);
        }

        @Override
        protected void write(ActionRequest request, VisitEventCreate action) {
            request.set(this.visitId, action.visitId());
            request.setBody(this.event, action.event());
        }

        @Override
        protected VisitEventCreate read(ActionRequest request) {
            return new VisitEventCreate()
                    .withVisitId(request.get(this.visitId))
                    .withEvent(request.body(this.event));
        }

        @Override
        protected Outcome outcome(ApiReply<VisitRow> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
