package br.com.wdc.petshop.api.cash;

import java.util.Set;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionBody;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.Api;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.Codecs;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.framework.api.JsonCodec;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectInput;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectOutput;
import br.com.wdc.petshop.api.cash.CashStructs.CashSummary;
import br.com.wdc.petshop.api.user.UserStructs.Profile;
import io.swagger.v3.oas.annotations.media.Schema;

/** Opens today's register of a unit (profiles MANAGER or CASHIER): one a day. */
public final class CashRegisterCreate implements ApiAction<CashRegisterCreate.Outcome> {

    /** Who may carry it out. */
    public static final Set<String> ROLES = Profile.roles(CashStructs.OPERATORS);

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final NewRegister register;

    public CashRegisterCreate() {
        this(null);
    }

    private CashRegisterCreate(NewRegister register) {
        this.register = register;
    }

    /** The register. */
    public CashRegisterCreate withRegister(NewRegister register) {
        return new CashRegisterCreate(register);
    }

    public NewRegister register() {
        return register;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param register the register opened
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(CashSummary register, ApiTiming timing) {
    }

    /**
     * What opening a register writes
     *
     * @param unitId the unit: one of the user's
     * @param opening the change, 0 to R$ 100,000.00, in cents
     */
    @Schema(description = "What opening a register writes")
    public record NewRegister(
            @Schema(description = "The unit: one of the user's") Long unitId,
            @Schema(description = "The change, 0 to R$ 100,000.00, in cents") Integer opening) {

        public static final JsonCodec<NewRegister> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, NewRegister value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("unitId");
                Codecs.LONG.write(out, value.unitId);
                out.name("opening");
                Codecs.INT.write(out, value.opening);
                out.endObject();
            }

            @Override
            public NewRegister read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                Long unitId = null;
                Integer opening = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "unitId" -> unitId = Codecs.LONG.read(in);
                    case "opening" -> opening = Codecs.INT.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new NewRegister(unitId, opening);
            }
        };
    }

    /** {@code POST /cash-registers}. */
    public static final class Contract extends ActionContract<CashRegisterCreate, CashSummary, Outcome> {

        private final ActionBody<NewRegister> register = body(NewRegister.CODEC, NewRegister.class, "The register");

        private Contract() {
            super(HttpMethod.POST, "/cash-registers", "cash",
                    "Opens today's register (profiles MANAGER or CASHIER)",
                    ActionAnswer.of(CashSummary.CODEC, CashSummary.class),
                    Api.Error.FORBIDDEN,
                    CashStructs.Error.UNIT_NOT_YOURS,
                    CashStructs.Error.ALREADY_OPEN,
                    CashStructs.Error.INVALID_AMOUNT);
        }

        @Override
        protected void write(ActionRequest request, CashRegisterCreate action) {
            request.setBody(this.register, action.register());
        }

        @Override
        protected CashRegisterCreate read(ActionRequest request) {
            return new CashRegisterCreate()
                    .withRegister(request.body(this.register));
        }

        @Override
        protected Outcome outcome(ApiReply<CashSummary> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
