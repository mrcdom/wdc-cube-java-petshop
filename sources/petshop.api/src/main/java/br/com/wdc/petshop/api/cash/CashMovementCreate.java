package br.com.wdc.petshop.api.cash;

import java.util.Set;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionBody;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionParam;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.Api;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.Codecs;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.framework.api.JsonCodec;
import br.com.wdc.framework.api.ParamType;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectInput;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectOutput;
import br.com.wdc.petshop.api.cash.CashStructs.CashMovementKind;
import br.com.wdc.petshop.api.cash.CashStructs.CashSummary;
import br.com.wdc.petshop.api.user.UserStructs.Profile;
import io.swagger.v3.oas.annotations.media.Schema;

/** A withdrawal or a top-up of an open register's cash (profiles MANAGER or CASHIER). */
public final class CashMovementCreate implements ApiAction<CashMovementCreate.Outcome> {

    /** Who may carry it out. */
    public static final Set<String> ROLES = Profile.roles(CashStructs.OPERATORS);

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final Long registerId;

    private final NewMovement movement;

    public CashMovementCreate() {
        this(null, null);
    }

    private CashMovementCreate(Long registerId, NewMovement movement) {
        this.registerId = registerId;
        this.movement = movement;
    }

    /** The register. */
    public CashMovementCreate withRegisterId(Long registerId) {
        return new CashMovementCreate(registerId, movement);
    }

    public Long registerId() {
        return registerId;
    }

    /** The movement. */
    public CashMovementCreate withMovement(NewMovement movement) {
        return new CashMovementCreate(registerId, movement);
    }

    public NewMovement movement() {
        return movement;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param register the register as it now stands
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(CashSummary register, ApiTiming timing) {
    }

    /**
     * What a movement writes
     *
     * @param kind taken out or put in
     * @param amount in cents, 1 to R$ 100,000.00; a withdrawal, up to the cash expected
     * @param note what it is for, up to 200 letters; null: nothing said
     */
    @Schema(description = "What a movement writes")
    public record NewMovement(
            @Schema(description = "Taken out or put in") CashMovementKind kind,
            @Schema(description = "In cents, 1 to R$ 100,000.00; a withdrawal, up to the cash expected") Integer amount,
            @Schema(description = "What it is for, up to 200 letters; null: nothing said") String note) {

        public static final JsonCodec<NewMovement> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, NewMovement value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("kind");
                CashMovementKind.CODEC.write(out, value.kind);
                out.name("amount");
                Codecs.INT.write(out, value.amount);
                out.name("note");
                Codecs.STRING.write(out, value.note);
                out.endObject();
            }

            @Override
            public NewMovement read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                CashMovementKind kind = null;
                Integer amount = null;
                String note = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "kind" -> kind = CashMovementKind.CODEC.read(in);
                    case "amount" -> amount = Codecs.INT.read(in);
                    case "note" -> note = Codecs.STRING.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new NewMovement(kind, amount, note);
            }
        };
    }

    /** {@code POST /cash-registers/{registerId}/movements}. */
    public static final class Contract extends ActionContract<CashMovementCreate, CashSummary, Outcome> {

        private final ActionParam<Long> registerId = path("registerId", ParamType.LONG, "The register");
        private final ActionBody<NewMovement> movement = body(NewMovement.CODEC, NewMovement.class, "The movement");

        private Contract() {
            super(HttpMethod.POST, "/cash-registers/{registerId}/movements", "cash",
                    "Moves a register's cash (profiles MANAGER or CASHIER)",
                    ActionAnswer.of(CashSummary.CODEC, CashSummary.class),
                    Api.Error.FORBIDDEN,
                    CashStructs.Error.REGISTER_NOT_FOUND,
                    CashStructs.Error.ALREADY_CLOSED,
                    CashStructs.Error.INVALID_AMOUNT,
                    CashStructs.Error.WITHDRAWAL_TOO_HIGH);
        }

        @Override
        protected void write(ActionRequest request, CashMovementCreate action) {
            request.set(this.registerId, action.registerId());
            request.setBody(this.movement, action.movement());
        }

        @Override
        protected CashMovementCreate read(ActionRequest request) {
            return new CashMovementCreate()
                    .withRegisterId(request.get(this.registerId))
                    .withMovement(request.body(this.movement));
        }

        @Override
        protected Outcome outcome(ApiReply<CashSummary> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
