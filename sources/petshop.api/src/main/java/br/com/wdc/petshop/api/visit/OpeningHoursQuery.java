package br.com.wdc.petshop.api.visit;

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
import io.swagger.v3.oas.annotations.media.Schema;

/** A unit's hours on each day of a range: those of the day's weekday, none on a holiday. */
public final class OpeningHoursQuery implements ApiAction<OpeningHoursQuery.Outcome> {

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    /**
     * What it answers.
     *
     * @param days each day of the range, in order
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(List<OpeningDay> days, ApiTiming timing) {
    }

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

    /** The first day, YYYY-MM-DD: today when absent. */
    public OpeningHoursQuery withFrom(String from) {
        return new OpeningHoursQuery(unitId, from, to);
    }

    /** The last day, YYYY-MM-DD: the first when absent. */
    public OpeningHoursQuery withTo(String to) {
        return new OpeningHoursQuery(unitId, from, to);
    }

    public Long unitId() {
        return unitId;
    }

    public String from() {
        return from;
    }

    public String to() {
        return to;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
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

    /**
     * A unit's hours on a day
     *
     * @param day the day, YYYY-MM-DD
     * @param opensAt when it opens, HH:MM; null when it is closed
     * @param closesAt when it closes, HH:MM; null when it is closed
     */
    @Schema(description = "A unit's hours on a day")
    public record OpeningDay(
            @Schema(description = "The day, YYYY-MM-DD") String day,
            @Schema(description = "When it opens, HH:MM; null when it is closed") String opensAt,
            @Schema(description = "When it closes, HH:MM; null when it is closed") String closesAt) {

        public static final JsonCodec<OpeningDay> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, OpeningDay value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("day");
                Codecs.STRING.write(out, value.day);
                out.name("opensAt");
                Codecs.STRING.write(out, value.opensAt);
                out.name("closesAt");
                Codecs.STRING.write(out, value.closesAt);
                out.endObject();
            }

            @Override
            public OpeningDay read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                String day = null;
                String opensAt = null;
                String closesAt = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "day" -> day = Codecs.STRING.read(in);
                    case "opensAt" -> opensAt = Codecs.STRING.read(in);
                    case "closesAt" -> closesAt = Codecs.STRING.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new OpeningDay(day, opensAt, closesAt);
            }
        };
    }
}
