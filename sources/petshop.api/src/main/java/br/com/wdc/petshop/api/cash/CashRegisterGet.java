package br.com.wdc.petshop.api.cash;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionParam;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.framework.api.ParamType;
import br.com.wdc.petshop.api.cash.CashStructs.CashSummary;

/** A register of the user's units, with the day's totals. */
public final class CashRegisterGet implements ApiAction<CashRegisterGet.Outcome> {

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    /**
     * What it answers.
     *
     * @param register the register
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(CashSummary register, ApiTiming timing) {
    }

    private final Long registerId;

    public CashRegisterGet() {
        this(null);
    }

    private CashRegisterGet(Long registerId) {
        this.registerId = registerId;
    }

    /** The register. */
    public CashRegisterGet withRegisterId(Long registerId) {
        return new CashRegisterGet(registerId);
    }

    public Long registerId() {
        return registerId;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /** {@code GET /cash-registers/{registerId}}. */
    public static final class Contract extends ActionContract<CashRegisterGet, CashSummary, Outcome> {

        private final ActionParam<Long> registerId = path("registerId", ParamType.LONG, "The register");

        private Contract() {
            super(HttpMethod.GET, "/cash-registers/{registerId}", "cash",
                    "A register",
                    ActionAnswer.of(CashSummary.CODEC, CashSummary.class),
                    CashStructs.Error.REGISTER_NOT_FOUND);
        }

        @Override
        protected void write(ActionRequest request, CashRegisterGet action) {
            request.set(this.registerId, action.registerId());
        }

        @Override
        protected CashRegisterGet read(ActionRequest request) {
            return new CashRegisterGet()
                    .withRegisterId(request.get(this.registerId));
        }

        @Override
        protected Outcome outcome(ApiReply<CashSummary> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
