package br.com.wdc.petshop.api.visit;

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

/** A visit, with its timeline. */
public final class VisitGet implements ApiAction<VisitGet.Outcome> {

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final Long visitId;

    public VisitGet() {
        this(null);
    }

    private VisitGet(Long visitId) {
        this.visitId = visitId;
    }

    /** The visit. */
    public VisitGet withVisitId(Long visitId) {
        return new VisitGet(visitId);
    }

    public Long visitId() {
        return visitId;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param visit the visit
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(VisitRow visit, ApiTiming timing) {
    }

    /** {@code GET /visits/{visitId}}. */
    public static final class Contract extends ActionContract<VisitGet, VisitRow, Outcome> {

        private final ActionParam<Long> visitId = path("visitId", ParamType.LONG, "The visit");

        private Contract() {
            super(HttpMethod.GET, "/visits/{visitId}", "visit",
                    "A visit",
                    ActionAnswer.of(VisitRow.CODEC, VisitRow.class),
                    VisitStructs.Error.VISIT_NOT_FOUND);
        }

        @Override
        protected void write(ActionRequest request, VisitGet action) {
            request.set(this.visitId, action.visitId());
        }

        @Override
        protected VisitGet read(ActionRequest request) {
            return new VisitGet()
                    .withVisitId(request.get(this.visitId));
        }

        @Override
        protected Outcome outcome(ApiReply<VisitRow> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
