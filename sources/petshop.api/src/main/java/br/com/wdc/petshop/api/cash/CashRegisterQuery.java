package br.com.wdc.petshop.api.cash;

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
import br.com.wdc.petshop.api.cash.CashStructs.CashSummary;

/** A unit's registers, the most recent day first: the day's, or those of the last 30 days. */
public final class CashRegisterQuery implements ApiAction<CashRegisterQuery.Outcome> {

    /** How far back the registers go when no day is asked: the last 30 days. */
    public static final int HISTORY_DAYS = 30;

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final Long unitId;

    private final String date;

    public CashRegisterQuery() {
        this(null, null);
    }

    private CashRegisterQuery(Long unitId, String date) {
        this.unitId = unitId;
        this.date = date;
    }

    /** The unit: one of the user's; their first when absent. */
    public CashRegisterQuery withUnitId(Long unitId) {
        return new CashRegisterQuery(unitId, date);
    }

    public Long unitId() {
        return unitId;
    }

    /** Only the register of the day, YYYY-MM-DD. */
    public CashRegisterQuery withDate(String date) {
        return new CashRegisterQuery(unitId, date);
    }

    public String date() {
        return date;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param registers the registers
     * @param timing    how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(List<CashSummary> registers, ApiTiming timing) {
    }

    /** {@code GET /cash-registers}. */
    public static final class Contract extends ActionContract<CashRegisterQuery, List<CashSummary>, Outcome> {

        private final ActionParam<Long> unitId = query("unit", ParamType.LONG,
                "The unit: one of the user's; their first when absent").atLeast(1);
        private final ActionParam<String> date = query("date", ParamType.STRING,
                "Only the register of the day, YYYY-MM-DD");

        private Contract() {
            super(HttpMethod.GET, "/cash-registers", "cash",
                    "A unit's registers",
                    ActionAnswer.listOf(CashSummary.CODEC, CashSummary.class),
                    CashStructs.Error.UNIT_NOT_YOURS);
        }

        @Override
        protected void write(ActionRequest request, CashRegisterQuery action) {
            request.set(this.unitId, action.unitId());
            request.set(this.date, action.date());
        }

        @Override
        protected CashRegisterQuery read(ActionRequest request) {
            return new CashRegisterQuery()
                    .withUnitId(request.get(this.unitId))
                    .withDate(request.get(this.date));
        }

        @Override
        protected Outcome outcome(ApiReply<List<CashSummary>> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
