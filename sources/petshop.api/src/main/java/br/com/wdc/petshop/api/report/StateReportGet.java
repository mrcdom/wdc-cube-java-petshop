package br.com.wdc.petshop.api.report;

import java.util.List;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionParam;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.Codecs;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.framework.api.JsonCodec;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectInput;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectOutput;
import br.com.wdc.petshop.api.report.ReportStructs.ReportPeriod;
import io.swagger.v3.oas.annotations.media.Schema;

/** The customers and the paid revenue of a period per state, over the user's units: the map. */
public final class StateReportGet implements ApiAction<StateReportGet.Outcome> {

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final ReportPeriod period;

    public StateReportGet() {
        this(null);
    }

    private StateReportGet(ReportPeriod period) {
        this.period = period;
    }

    /** The period, ending today; DAYS30 when absent. */
    public StateReportGet withPeriod(ReportPeriod period) {
        return new StateReportGet(period);
    }

    public ReportPeriod period() {
        return period;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param states the states, by their two letters
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(List<StateRow> states, ApiTiming timing) {
    }

    /**
     * A state's customers and paid revenue
     *
     * @param state its two letters
     * @param customers the customers of its units
     * @param revenue in cents, in the period
     */
    @Schema(description = "A state's customers and paid revenue")
    public record StateRow(
            @Schema(description = "Its two letters") String state,
            @Schema(description = "The customers of its units") Long customers,
            @Schema(description = "In cents, in the period") Long revenue) {

        public static final JsonCodec<StateRow> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, StateRow value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("state");
                Codecs.STRING.write(out, value.state);
                out.name("customers");
                Codecs.LONG.write(out, value.customers);
                out.name("revenue");
                Codecs.LONG.write(out, value.revenue);
                out.endObject();
            }

            @Override
            public StateRow read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                String state = null;
                Long customers = null;
                Long revenue = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "state" -> state = Codecs.STRING.read(in);
                    case "customers" -> customers = Codecs.LONG.read(in);
                    case "revenue" -> revenue = Codecs.LONG.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new StateRow(state, customers, revenue);
            }
        };
    }

    /** {@code GET /reports/states}. */
    public static final class Contract extends ActionContract<StateReportGet, List<StateRow>, Outcome> {

        private final ActionParam<ReportPeriod> period = query("period", ReportPeriod.PARAM,
                "The period, ending today; DAYS30 when absent");

        private Contract() {
            super(HttpMethod.GET, "/reports/states", "report",
                    "The customers and revenue per state",
                    ActionAnswer.listOf(StateRow.CODEC, StateRow.class));
        }

        @Override
        protected void write(ActionRequest request, StateReportGet action) {
            request.set(this.period, action.period());
        }

        @Override
        protected StateReportGet read(ActionRequest request) {
            return new StateReportGet()
                    .withPeriod(request.get(this.period));
        }

        @Override
        protected Outcome outcome(ApiReply<List<StateRow>> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
