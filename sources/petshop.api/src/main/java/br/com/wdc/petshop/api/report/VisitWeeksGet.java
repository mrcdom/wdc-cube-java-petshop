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
import br.com.wdc.framework.api.ParamType;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectInput;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectOutput;
import br.com.wdc.petshop.api.report.ReportStructs.ReportPeriod;
import io.swagger.v3.oas.annotations.media.Schema;

/** The visits of a period (not cancelled) per week and category of their first service. */
public final class VisitWeeksGet implements ApiAction<VisitWeeksGet.Outcome> {

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final Long unitId;

    private final ReportPeriod period;

    public VisitWeeksGet() {
        this(null, null);
    }

    private VisitWeeksGet(Long unitId, ReportPeriod period) {
        this.unitId = unitId;
        this.period = period;
    }

    /** The unit; every one of the user's when absent. */
    public VisitWeeksGet withUnitId(Long unitId) {
        return new VisitWeeksGet(unitId, period);
    }

    public Long unitId() {
        return unitId;
    }

    /** The period, ending today; DAYS90 when absent. */
    public VisitWeeksGet withPeriod(ReportPeriod period) {
        return new VisitWeeksGet(unitId, period);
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
     * @param weeks the weeks, the oldest first
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(List<VisitWeek> weeks, ApiTiming timing) {
    }

    /**
     * A week's visits per category of their first service
     *
     * @param week its Monday, YYYY-MM-DD
     * @param counts A category each, in the services' categories' order
     */
    @Schema(description = "A week's visits per category of their first service")
    public record VisitWeek(
            @Schema(description = "Its Monday, YYYY-MM-DD") String week,
            @Schema(description = "A category each, in the services' categories' order") List<Long> counts) {

        public static final JsonCodec<VisitWeek> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, VisitWeek value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("week");
                Codecs.STRING.write(out, value.week);
                out.name("counts");
                Codecs.listOf(Codecs.LONG).write(out, value.counts);
                out.endObject();
            }

            @Override
            public VisitWeek read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                String week = null;
                List<Long> counts = List.of();
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "week" -> week = Codecs.STRING.read(in);
                    case "counts" -> counts = Codecs.listOf(Codecs.LONG).read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new VisitWeek(week, counts);
            }
        };
    }

    /** {@code GET /reports/visit-weeks}. */
    public static final class Contract extends ActionContract<VisitWeeksGet, List<VisitWeek>, Outcome> {

        private final ActionParam<Long> unitId = query("unit", ParamType.LONG,
                "The unit; every one of the user's when absent").atLeast(1);
        private final ActionParam<ReportPeriod> period = query("period", ReportPeriod.PARAM,
                "The period, ending today; DAYS90 when absent");

        private Contract() {
            super(HttpMethod.GET, "/reports/visit-weeks", "report",
                    "The visits per week and category",
                    ActionAnswer.listOf(VisitWeek.CODEC, VisitWeek.class),
                    ReportStructs.Error.UNIT_NOT_YOURS);
        }

        @Override
        protected void write(ActionRequest request, VisitWeeksGet action) {
            request.set(this.unitId, action.unitId());
            request.set(this.period, action.period());
        }

        @Override
        protected VisitWeeksGet read(ActionRequest request) {
            return new VisitWeeksGet()
                    .withUnitId(request.get(this.unitId))
                    .withPeriod(request.get(this.period));
        }

        @Override
        protected Outcome outcome(ApiReply<List<VisitWeek>> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
