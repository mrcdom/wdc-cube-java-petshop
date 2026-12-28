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

/**
 * The free times for services on a day, every 15 minutes: of a professional, or of each one of the team that
 * provides them who works at the unit on the day; within its hours, after now,
         and clear of their other visits (boarding
 * has no conflicts). None when the unit is closed.
 */
public final class FreeSlotQuery implements ApiAction<FreeSlotQuery.Outcome> {

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    /**
     * What it answers.
     *
     * @param slots the free times, by professional, then start
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(List<FreeSlot> slots, ApiTiming timing) {
    }

    private final Long unitId;

    private final String date;

    private final List<Long> serviceIds;

    private final Long professionalId;

    public FreeSlotQuery() {
        this(null, null, null, null);
    }

    private FreeSlotQuery(Long unitId, String date, List<Long> serviceIds, Long professionalId) {
        this.unitId = unitId;
        this.date = date;
        this.serviceIds = serviceIds;
        this.professionalId = professionalId;
    }

    /** The unit: the user's first when absent. */
    public FreeSlotQuery withUnitId(Long unitId) {
        return new FreeSlotQuery(unitId, date, serviceIds, professionalId);
    }

    /** The day, YYYY-MM-DD: today when absent. */
    public FreeSlotQuery withDate(String date) {
        return new FreeSlotQuery(unitId, date, serviceIds, professionalId);
    }

    /** The visit's services. */
    public FreeSlotQuery withServiceIds(List<Long> serviceIds) {
        return new FreeSlotQuery(unitId, date, serviceIds, professionalId);
    }

    /** Only the professional's. */
    public FreeSlotQuery withProfessionalId(Long professionalId) {
        return new FreeSlotQuery(unitId, date, serviceIds, professionalId);
    }

    public Long unitId() {
        return unitId;
    }

    public String date() {
        return date;
    }

    public List<Long> serviceIds() {
        return serviceIds;
    }

    public Long professionalId() {
        return professionalId;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /** {@code GET /visits/free-slots}. */
    public static final class Contract extends ActionContract<FreeSlotQuery, List<FreeSlot>, Outcome> {

        private final ActionParam<Long> unitId = query("unit", ParamType.LONG,
                "The unit: the user's first when absent").atLeast(1);
        private final ActionParam<String> date = query("date", ParamType.STRING,
                "The day, YYYY-MM-DD: today when absent");
        private final ActionParam<List<Long>> serviceIds = queryList("services", ParamType.LONG,
                "The visit's services");
        private final ActionParam<Long> professionalId = query("professional", ParamType.LONG,
                "Only the professional's").atLeast(1);

        private Contract() {
            super(HttpMethod.GET, "/visits/free-slots", "visit",
                    "The free times for services on a day",
                    ActionAnswer.listOf(FreeSlot.CODEC, FreeSlot.class),
                    VisitStructs.Error.UNIT_NOT_YOURS,
                    VisitStructs.Error.SERVICE_REQUIRED,
                    VisitStructs.Error.SERVICE_MISSING,
                    VisitStructs.Error.MIXED_PROFESSIONALS);
        }

        @Override
        protected void write(ActionRequest request, FreeSlotQuery action) {
            request.set(this.unitId, action.unitId());
            request.set(this.date, action.date());
            request.set(this.serviceIds, action.serviceIds());
            request.set(this.professionalId, action.professionalId());
        }

        @Override
        protected FreeSlotQuery read(ActionRequest request) {
            return new FreeSlotQuery()
                    .withUnitId(request.get(this.unitId))
                    .withDate(request.get(this.date))
                    .withServiceIds(request.get(this.serviceIds))
                    .withProfessionalId(request.get(this.professionalId));
        }

        @Override
        protected Outcome outcome(ApiReply<List<FreeSlot>> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }

    /**
     * A professional's free time
     *
     * @param professionalId the professional
     * @param professionalName their name
     * @param start when it starts, YYYY-MM-DDTHH:MM
     * @param end when the services would end, likewise
     */
    @Schema(description = "A professional's free time")
    public record FreeSlot(
            @Schema(description = "The professional") Long professionalId,
            @Schema(description = "Their name") String professionalName,
            @Schema(description = "When it starts, YYYY-MM-DDTHH:MM") String start,
            @Schema(description = "When the services would end, likewise") String end) {

        public static final JsonCodec<FreeSlot> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, FreeSlot value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("professionalId");
                Codecs.LONG.write(out, value.professionalId);
                out.name("professionalName");
                Codecs.STRING.write(out, value.professionalName);
                out.name("start");
                Codecs.STRING.write(out, value.start);
                out.name("end");
                Codecs.STRING.write(out, value.end);
                out.endObject();
            }

            @Override
            public FreeSlot read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                Long professionalId = null;
                String professionalName = null;
                String start = null;
                String end = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "professionalId" -> professionalId = Codecs.LONG.read(in);
                    case "professionalName" -> professionalName = Codecs.STRING.read(in);
                    case "start" -> start = Codecs.STRING.read(in);
                    case "end" -> end = Codecs.STRING.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new FreeSlot(professionalId, professionalName, start, end);
            }
        };
    }
}
