package br.com.wdc.petshop.api.visit;

import java.util.List;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionParam;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.framework.api.JsonCodec;
import br.com.wdc.framework.api.JsonRecord;
import br.com.wdc.framework.api.ParamType;
import io.swagger.v3.oas.annotations.media.Schema;

/** A unit's hours on each day of a range: those of the day's weekday, none on a holiday. */
public final class OpeningHoursQuery implements ApiAction<OpeningHoursQuery.Outcome> {

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final Long unitId;

    private final String from;

    private final String to;

    public OpeningHoursQuery() {
        this(null, null, null);
    }

    private OpeningHoursQuery(Long unitId, String from, String to) {
        this.unitId = unitId;
        this.from = from;
        this.to = to;
    }

    /** The unit: the user's first when absent. */
    public OpeningHoursQuery withUnitId(Long unitId) {
        return new OpeningHoursQuery(unitId, from, to);
    }

    public Long unitId() {
        return unitId;
    }

    /** The first day, YYYY-MM-DD: today when absent. */
    public OpeningHoursQuery withFrom(String from) {
        return new OpeningHoursQuery(unitId, from, to);
    }

    public String from() {
        return from;
    }

    /** The last day, YYYY-MM-DD: the first when absent. */
    public OpeningHoursQuery withTo(String to) {
        return new OpeningHoursQuery(unitId, from, to);
    }

    public String to() {
        return to;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param days   each day of the range, in order
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(List<OpeningDay> days, ApiTiming timing) {
    }

    /**
     * A unit's hours on a day
     *
     * @param day      the day, YYYY-MM-DD
     * @param opensAt  when it opens, HH:MM; null when it is closed
     * @param closesAt when it closes, HH:MM; null when it is closed
     */
    @Schema(description = "A unit's hours on a day")
    @JsonRecord
    public record OpeningDay(
            @Schema(description = "The day, YYYY-MM-DD") String day,
            @Schema(description = "When it opens, HH:MM; null when it is closed") String opensAt,
            @Schema(description = "When it closes, HH:MM; null when it is closed") String closesAt) {

        public static final JsonCodec<OpeningDay> CODEC = OpeningHoursQueryOpeningDayCodec.INSTANCE;
    }

    /** {@code GET /visits/hours}. */
    public static final class Contract extends ActionContract<OpeningHoursQuery, List<OpeningDay>, Outcome> {

        private final ActionParam<Long> unitId = query("unit", ParamType.LONG,
                "The unit: the user's first when absent").atLeast(1);
        private final ActionParam<String> from = query("from", ParamType.STRING,
                "The first day, YYYY-MM-DD: today when absent");
        private final ActionParam<String> to = query("to", ParamType.STRING,
                "The last day, YYYY-MM-DD: the first when absent");

        private Contract() {
            super(HttpMethod.GET, "/visits/hours", "visit",
                    "A unit's hours on each day of a range",
                    ActionAnswer.listOf(OpeningDay.CODEC, OpeningDay.class),
                    VisitStructs.Error.UNIT_NOT_YOURS,
                    VisitStructs.Error.RANGE_ORDER,
                    VisitStructs.Error.RANGE_MAX);
        }

        @Override
        protected void write(ActionRequest request, OpeningHoursQuery action) {
            request.set(this.unitId, action.unitId());
            request.set(this.from, action.from());
            request.set(this.to, action.to());
        }

        @Override
        protected OpeningHoursQuery read(ActionRequest request) {
            return new OpeningHoursQuery()
                    .withUnitId(request.get(this.unitId))
                    .withFrom(request.get(this.from))
                    .withTo(request.get(this.to));
        }

        @Override
        protected Outcome outcome(ApiReply<List<OpeningDay>> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
