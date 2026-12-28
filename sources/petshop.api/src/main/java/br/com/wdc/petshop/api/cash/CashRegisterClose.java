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
import br.com.wdc.petshop.api.cash.CashStructs.CashSummary;
import br.com.wdc.petshop.api.user.UserStructs.Profile;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Closes an open register (profiles MANAGER or CASHIER) with the cash counted, and its difference from the
 * expected; with draft sales on the day, only when forced.
 */
public final class CashRegisterClose implements ApiAction<CashRegisterClose.Outcome> {

    /** Who may carry it out. */
    public static final Set<String> ROLES = Profile.roles(CashStructs.OPERATORS);

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final Long registerId;

    private final Closing closing;

    public CashRegisterClose() {
        this(null, null);
    }

    private CashRegisterClose(Long registerId, Closing closing) {
        this.registerId = registerId;
        this.closing = closing;
    }

    /** The register. */
    public CashRegisterClose withRegisterId(Long registerId) {
        return new CashRegisterClose(registerId, closing);
    }

    public Long registerId() {
        return registerId;
    }

    /** The closing. */
    public CashRegisterClose withClosing(Closing closing) {
        return new CashRegisterClose(registerId, closing);
    }

    public Closing closing() {
        return closing;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param register the register closed
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(CashSummary register, ApiTiming timing) {
    }

    /**
     * What a closing writes
     *
     * @param counted the cash counted, in cents
     * @param force closes even with draft sales on the day; null: no
     */
    @Schema(description = "What a closing writes")
    public record Closing(
            @Schema(description = "The cash counted, in cents") Integer counted,
            @Schema(description = "Closes even with draft sales on the day; null: no") Boolean force) {

        public static final JsonCodec<Closing> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, Closing value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("counted");
                Codecs.INT.write(out, value.counted);
                out.name("force");
                Codecs.BOOLEAN.write(out, value.force);
                out.endObject();
            }

            @Override
            public Closing read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                Integer counted = null;
                Boolean force = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "counted" -> counted = Codecs.INT.read(in);
                    case "force" -> force = Codecs.BOOLEAN.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new Closing(counted, force);
            }
        };
    }

    /** {@code POST /cash-registers/{registerId}/closing}. */
    public static final class Contract extends ActionContract<CashRegisterClose, CashSummary, Outcome> {

        private final ActionParam<Long> registerId = path("registerId", ParamType.LONG, "The register");
        private final ActionBody<Closing> closing = body(Closing.CODEC, Closing.class, "The closing");

        private Contract() {
            super(HttpMethod.POST, "/cash-registers/{registerId}/closing", "cash",
                    "Closes a register (profiles MANAGER or CASHIER)",
                    ActionAnswer.of(CashSummary.CODEC, CashSummary.class),
                    Api.Error.FORBIDDEN,
                    CashStructs.Error.REGISTER_NOT_FOUND,
                    CashStructs.Error.ALREADY_CLOSED,
                    CashStructs.Error.INVALID_AMOUNT,
                    CashStructs.Error.DRAFT_SALES);
        }

        @Override
        protected void write(ActionRequest request, CashRegisterClose action) {
            request.set(this.registerId, action.registerId());
            request.setBody(this.closing, action.closing());
        }

        @Override
        protected CashRegisterClose read(ActionRequest request) {
            return new CashRegisterClose()
                    .withRegisterId(request.get(this.registerId))
                    .withClosing(request.body(this.closing));
        }

        @Override
        protected Outcome outcome(ApiReply<CashSummary> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
