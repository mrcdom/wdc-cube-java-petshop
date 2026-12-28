package br.com.wdc.petshop.api.visit;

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
import br.com.wdc.petshop.api.user.UserStructs.Profile;
import br.com.wdc.petshop.api.visit.VisitStructs.NewVisit;
import br.com.wdc.petshop.api.visit.VisitStructs.VisitRow;

/**
 * Books a visit (profiles MANAGER, RECEPTIONIST or VETERINARIAN): the professional, the unit's hours and the
 * professional's other visits checked; it is born SCHEDULED, the first event of its timeline.
 */
public final class VisitCreate implements ApiAction<VisitCreate.Outcome> {

    /** Who may carry it out. */
    public static final Set<String> ROLES = Profile.roles(VisitStructs.BOOKERS);

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final NewVisit visit;

    public VisitCreate() {
        this(null);
    }

    private VisitCreate(NewVisit visit) {
        this.visit = visit;
    }

    /** The booking. */
    public VisitCreate withVisit(NewVisit visit) {
        return new VisitCreate(visit);
    }

    public NewVisit visit() {
        return visit;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param visit the visit booked
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(VisitRow visit, ApiTiming timing) {
    }

    /** {@code POST /visits}. */
    public static final class Contract extends ActionContract<VisitCreate, VisitRow, Outcome> {

        private final ActionBody<NewVisit> visit = body(NewVisit.CODEC, NewVisit.class, "The booking");

        private Contract() {
            super(HttpMethod.POST, "/visits", "visit",
                    "Books a visit (profiles MANAGER, RECEPTIONIST or VETERINARIAN)",
                    ActionAnswer.of(VisitRow.CODEC, VisitRow.class),
                    Api.Error.FORBIDDEN,
                    VisitStructs.Error.UNIT_NOT_YOURS,
                    VisitStructs.Error.PET_MISSING,
                    VisitStructs.Error.PAST,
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
        protected void write(ActionRequest request, VisitCreate action) {
            request.setBody(this.visit, action.visit());
        }

        @Override
        protected VisitCreate read(ActionRequest request) {
            return new VisitCreate()
                    .withVisit(request.body(this.visit));
        }

        @Override
        protected Outcome outcome(ApiReply<VisitRow> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
