package br.com.wdc.petshop.api.visit;

import java.util.List;
import java.util.Set;

import br.com.wdc.framework.api.ApiError;
import br.com.wdc.framework.api.Codecs;
import br.com.wdc.framework.api.JsonCodec;
import br.com.wdc.framework.api.ParamType;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectInput;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectOutput;
import br.com.wdc.petshop.api.service.ServiceStructs.ServiceCategory;
import br.com.wdc.petshop.api.user.UserStructs.Profile;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * What more than one action of the subject {@code visit} uses: who books, the status machine, its errors, and a
 * visit's row.
 */
public final class VisitStructs {

    /** Who books and reschedules visits. */
    public static final Set<Profile> BOOKERS = Set.of(Profile.MANAGER, Profile.RECEPTIONIST, Profile.VETERINARIAN);

    /** The longest notes of a visit. */
    public static final int NOTES_MAX = 500;

    /** The longest note of a status change. */
    public static final int NOTE_MAX = 300;

    /** The most days a range of opening hours has, its first included. */
    public static final int MAX_RANGE_DAYS = 63;

    /**
     * The most days a range of visits has, its first included: the schedule's week. A week of a unit stays within the
     * repositories' row cap, read at once.
     */
    public static final int MAX_VISIT_DAYS = 7;

    /** The free times' step, in minutes. */
    public static final int SLOT_MINUTES = 15;

    private VisitStructs() {
    }

    /** Where a visit is. */
    @Schema(description = "Where a visit is")
    public enum VisitStatus {

        /** Booked. */
        SCHEDULED,

        /** Confirmed by the customer. */
        CONFIRMED,

        /** Being carried out. */
        IN_PROGRESS,

        /** Done, the pet waiting. */
        READY,

        /** The pet gone home. */
        PICKED_UP,

        /** Called off. */
        CANCELLED;

        public static final JsonCodec<VisitStatus> CODEC = Codecs.enumOf(VisitStatus::valueOf);

        public static final ParamType<VisitStatus> PARAM = ParamType.enumOf(values(), VisitStatus::valueOf);

        /** Whether a visit in it moves to another time: it has not started. */
        public boolean movable() {
            return this == SCHEDULED || this == CONFIRMED;
        }

        /** The statuses a visit in this one goes to, in the order the schedule offers them. */
        public List<VisitStatus> next() {
            return switch (this) {
            case SCHEDULED -> List.of(CONFIRMED, IN_PROGRESS, CANCELLED);
            case CONFIRMED -> List.of(IN_PROGRESS, CANCELLED);
            case IN_PROGRESS -> List.of(READY);
            case READY -> List.of(PICKED_UP);
            case PICKED_UP, CANCELLED -> List.of();
            };
        }
    }

    /** The failures of the subject {@code visit}. */
    public enum Error implements ApiError {

        /** No such visit. */
        VISIT_NOT_FOUND(404, "No such visit."),

        /** A unit the user does not work at. */
        UNIT_NOT_YOURS(403, "The user does not work at the unit."),

        /** A range whose end is before its start. */
        RANGE_ORDER(400, "The range's end is before its start."),

        /** A range too long (its param {@code days}). */
        RANGE_MAX(400, "A range has more days than the query takes."),

        /** No service asked for. */
        SERVICE_REQUIRED(400, "Choose at least one service."),

        /** A service asked for that does not exist. */
        SERVICE_MISSING(400, "A service does not exist."),

        /** Services of different teams in one visit. */
        MIXED_PROFESSIONALS(400, "The services are of different teams."),

        /** A pet that does not exist. */
        PET_MISSING(400, "No such pet."),

        /** A professional that does not exist. */
        PROFESSIONAL_MISSING(400, "No such professional."),

        /** A professional who does not provide the services (its params {@code professional} and {@code service}). */
        NOT_PROVIDED(400, "The professional does not provide the service."),

        /** A start in the past. */
        PAST(400, "A visit does not start in the past."),

        /** A day the unit is closed. */
        CLOSED(400, "The unit is closed on the day."),

        /** A visit outside the unit's hours. */
        OUTSIDE_HOURS(400, "Outside the unit's hours."),

        /** A start that is no date and time. */
        INVALID_START(400, "A start is YYYY-MM-DDTHH:MM."),

        /** Notes over their length. */
        INVALID_NOTES(400, "The notes are too long."),

        /** A status that does not exist. */
        INVALID_STATUS(400, "No such status."),

        /** A professional off the unit's roster on the day (its params {@code professional} and {@code date}). */
        NOT_WORKING(409, "The professional does not work at the unit on the day."),

        /** A time the professional already has a visit at (its params {@code professional},
                {@code start} and {@code end}). */
        OVERLAP(409, "The professional already has a visit then."),

        /** Moving a visit that has started or ended. */
        MOVE_STATUS(409, "Only a scheduled or confirmed visit moves."),

        /** A status the current one does not lead to (its params {@code from} and {@code to}). */
        TRANSITION(409, "The visit does not go to that status.");

        private final int status;

        private final String message;

        Error(int status, String message) {
            this.status = status;
            this.message = message;
        }

        @Override
        public String subject() {
            return "visit";
        }

        @Override
        public int status() {
            return this.status;
        }

        @Override
        public String message() {
            return this.message;
        }
    }

    /**
     * A visit of the schedule, with its pet, customer, services and professional
     *
     * @param id the visit's key
     * @param unitId its unit
     * @param petId its pet
     * @param serviceIds its services, in order
     * @param professionalId who serves it
     * @param start when it starts, YYYY-MM-DDTHH:MM
     * @param end when it ends, likewise
     * @param status where it is
     * @param notes its notes, in the request's language
     * @param events its timeline, in order
     * @param petName the pet's name
     * @param speciesId the pet's species
     * @param customerId the pet's owner
     * @param customerName their name
     * @param serviceNames the services' names, in the request's language
     * @param category the first service's category: the schedule's type
     * @param color the first service's color, #rrggbb
     * @param professionalName the professional's name
     * @param price its price by the pet's size, in cents
     */
    @Schema(description = "A visit of the schedule, with its pet, customer, services and professional")
    public record VisitRow(
            @Schema(description = "The visit's key") Long id,
            @Schema(description = "Its unit") Long unitId,
            @Schema(description = "Its pet") Long petId,
            @Schema(description = "Its services, in order") List<Long> serviceIds,
            @Schema(description = "Who serves it") Long professionalId,
            @Schema(description = "When it starts, YYYY-MM-DDTHH:MM") String start,
            @Schema(description = "When it ends, likewise") String end,
            @Schema(description = "Where it is") VisitStatus status,
            @Schema(description = "Its notes, in the request's language") String notes,
            @Schema(description = "Its timeline, in order") List<VisitEventRow> events,
            @Schema(description = "The pet's name") String petName,
            @Schema(description = "The pet's species") String speciesId,
            @Schema(description = "The pet's owner") Long customerId,
            @Schema(description = "Their name") String customerName,
            @Schema(description = "The services' names, in the request's language") List<String> serviceNames,
            @Schema(description = "The first service's category: the schedule's type") ServiceCategory category,
            @Schema(description = "The first service's color, #rrggbb") String color,
            @Schema(description = "The professional's name") String professionalName,
            @Schema(description = "Its price by the pet's size, in cents") Integer price) {

        public static final JsonCodec<VisitRow> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, VisitRow value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("id");
                Codecs.LONG.write(out, value.id);
                out.name("unitId");
                Codecs.LONG.write(out, value.unitId);
                out.name("petId");
                Codecs.LONG.write(out, value.petId);
                out.name("serviceIds");
                Codecs.listOf(Codecs.LONG).write(out, value.serviceIds);
                out.name("professionalId");
                Codecs.LONG.write(out, value.professionalId);
                out.name("start");
                Codecs.STRING.write(out, value.start);
                out.name("end");
                Codecs.STRING.write(out, value.end);
                out.name("status");
                VisitStatus.CODEC.write(out, value.status);
                out.name("notes");
                Codecs.STRING.write(out, value.notes);
                out.name("events");
                Codecs.listOf(VisitEventRow.CODEC).write(out, value.events);
                out.name("petName");
                Codecs.STRING.write(out, value.petName);
                out.name("speciesId");
                Codecs.STRING.write(out, value.speciesId);
                out.name("customerId");
                Codecs.LONG.write(out, value.customerId);
                out.name("customerName");
                Codecs.STRING.write(out, value.customerName);
                out.name("serviceNames");
                Codecs.listOf(Codecs.STRING).write(out, value.serviceNames);
                out.name("category");
                ServiceCategory.CODEC.write(out, value.category);
                out.name("color");
                Codecs.STRING.write(out, value.color);
                out.name("professionalName");
                Codecs.STRING.write(out, value.professionalName);
                out.name("price");
                Codecs.INT.write(out, value.price);
                out.endObject();
            }

            @Override
            public VisitRow read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                Long id = null;
                Long unitId = null;
                Long petId = null;
                List<Long> serviceIds = List.of();
                Long professionalId = null;
                String start = null;
                String end = null;
                VisitStatus status = null;
                String notes = null;
                List<VisitEventRow> events = List.of();
                String petName = null;
                String speciesId = null;
                Long customerId = null;
                String customerName = null;
                List<String> serviceNames = List.of();
                ServiceCategory category = null;
                String color = null;
                String professionalName = null;
                Integer price = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "id" -> id = Codecs.LONG.read(in);
                    case "unitId" -> unitId = Codecs.LONG.read(in);
                    case "petId" -> petId = Codecs.LONG.read(in);
                    case "serviceIds" -> serviceIds = Codecs.listOf(Codecs.LONG).read(in);
                    case "professionalId" -> professionalId = Codecs.LONG.read(in);
                    case "start" -> start = Codecs.STRING.read(in);
                    case "end" -> end = Codecs.STRING.read(in);
                    case "status" -> status = VisitStatus.CODEC.read(in);
                    case "notes" -> notes = Codecs.STRING.read(in);
                    case "events" -> events = Codecs.listOf(VisitEventRow.CODEC).read(in);
                    case "petName" -> petName = Codecs.STRING.read(in);
                    case "speciesId" -> speciesId = Codecs.STRING.read(in);
                    case "customerId" -> customerId = Codecs.LONG.read(in);
                    case "customerName" -> customerName = Codecs.STRING.read(in);
                    case "serviceNames" -> serviceNames = Codecs.listOf(Codecs.STRING).read(in);
                    case "category" -> category = ServiceCategory.CODEC.read(in);
                    case "color" -> color = Codecs.STRING.read(in);
                    case "professionalName" -> professionalName = Codecs.STRING.read(in);
                    case "price" -> price = Codecs.INT.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new VisitRow(id, unitId, petId, serviceIds, professionalId, start, end, status, notes, events,
                        petName, speciesId, customerId, customerName, serviceNames, category, color, professionalName,
                                price);
            }
        };
    }

    /**
     * A change of a visit's status, in its timeline
     *
     * @param at when, YYYY-MM-DDTHH:MM
     * @param status the status it led to
     * @param userId who recorded it
     * @param userName their name
     * @param note its note, in the request's language; empty for none
     */
    @Schema(description = "A change of a visit's status, in its timeline")
    public record VisitEventRow(
            @Schema(description = "When, YYYY-MM-DDTHH:MM") String at,
            @Schema(description = "The status it led to") VisitStatus status,
            @Schema(description = "Who recorded it") Long userId,
            @Schema(description = "Their name") String userName,
            @Schema(description = "Its note, in the request's language; empty for none") String note) {

        public static final JsonCodec<VisitEventRow> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, VisitEventRow value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("at");
                Codecs.STRING.write(out, value.at);
                out.name("status");
                VisitStatus.CODEC.write(out, value.status);
                out.name("userId");
                Codecs.LONG.write(out, value.userId);
                out.name("userName");
                Codecs.STRING.write(out, value.userName);
                out.name("note");
                Codecs.STRING.write(out, value.note);
                out.endObject();
            }

            @Override
            public VisitEventRow read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                String at = null;
                VisitStatus status = null;
                Long userId = null;
                String userName = null;
                String note = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "at" -> at = Codecs.STRING.read(in);
                    case "status" -> status = VisitStatus.CODEC.read(in);
                    case "userId" -> userId = Codecs.LONG.read(in);
                    case "userName" -> userName = Codecs.STRING.read(in);
                    case "note" -> note = Codecs.STRING.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new VisitEventRow(at, status, userId, userName, note);
            }
        };
    }

    /**
     * What a booking writes
     *
     * @param unitId the unit: one of the user's
     * @param petId the pet
     * @param serviceIds the services, in order: at least one, all of one team
     * @param professionalId who serves it: one who provides the services and works at the unit on the day
     * @param start when it starts, YYYY-MM-DDTHH:MM: not in the past, within the unit's hours
     * @param notes its notes, up to 500 letters; empty for none
     */
    @Schema(description = "What a booking writes")
    public record NewVisit(
            @Schema(description = "The unit: one of the user's") Long unitId,
            @Schema(description = "The pet") Long petId,
            @Schema(description = "The services, in order: at least one, all of one team") List<Long> serviceIds,
            @Schema(description = "Who serves it: one who provides the services and works at the unit on the day")
                    Long professionalId,
            @Schema(description = "When it starts, YYYY-MM-DDTHH:MM: not in the past, within the unit's hours")
                    String start,
            @Schema(description = "Its notes, up to 500 letters; empty for none") String notes) {

        public static final JsonCodec<NewVisit> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, NewVisit value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("unitId");
                Codecs.LONG.write(out, value.unitId);
                out.name("petId");
                Codecs.LONG.write(out, value.petId);
                out.name("serviceIds");
                Codecs.listOf(Codecs.LONG).write(out, value.serviceIds);
                out.name("professionalId");
                Codecs.LONG.write(out, value.professionalId);
                out.name("start");
                Codecs.STRING.write(out, value.start);
                out.name("notes");
                Codecs.STRING.write(out, value.notes);
                out.endObject();
            }

            @Override
            public NewVisit read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                Long unitId = null;
                Long petId = null;
                List<Long> serviceIds = List.of();
                Long professionalId = null;
                String start = null;
                String notes = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "unitId" -> unitId = Codecs.LONG.read(in);
                    case "petId" -> petId = Codecs.LONG.read(in);
                    case "serviceIds" -> serviceIds = Codecs.listOf(Codecs.LONG).read(in);
                    case "professionalId" -> professionalId = Codecs.LONG.read(in);
                    case "start" -> start = Codecs.STRING.read(in);
                    case "notes" -> notes = Codecs.STRING.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new NewVisit(unitId, petId, serviceIds, professionalId, start, notes);
            }
        };
    }

    /**
     * What a change of a visit writes: the fields given, the others kept
     *
     * @param start A new start, YYYY-MM-DDTHH:MM
     * @param professionalId another professional
     * @param serviceIds other services; empty keeps them
     * @param notes its notes, up to 500 letters
     */
    @Schema(description = "What a change of a visit writes: the fields given, the others kept")
    public record VisitChanges(
            @Schema(description = "A new start, YYYY-MM-DDTHH:MM") String start,
            @Schema(description = "Another professional") Long professionalId,
            @Schema(description = "Other services; empty keeps them") List<Long> serviceIds,
            @Schema(description = "Its notes, up to 500 letters") String notes) {

        public static final JsonCodec<VisitChanges> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, VisitChanges value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("start");
                Codecs.STRING.write(out, value.start);
                out.name("professionalId");
                Codecs.LONG.write(out, value.professionalId);
                out.name("serviceIds");
                Codecs.listOf(Codecs.LONG).write(out, value.serviceIds);
                out.name("notes");
                Codecs.STRING.write(out, value.notes);
                out.endObject();
            }

            @Override
            public VisitChanges read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                String start = null;
                Long professionalId = null;
                List<Long> serviceIds = List.of();
                String notes = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "start" -> start = Codecs.STRING.read(in);
                    case "professionalId" -> professionalId = Codecs.LONG.read(in);
                    case "serviceIds" -> serviceIds = Codecs.listOf(Codecs.LONG).read(in);
                    case "notes" -> notes = Codecs.STRING.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new VisitChanges(start, professionalId, serviceIds, notes);
            }
        };
    }

    /**
     * A change of a visit's status
     *
     * @param status the status it goes to: one the current one leads to
     * @param note its note, up to 300 letters; empty for none
     */
    @Schema(description = "A change of a visit's status")
    public record VisitEventFields(
            @Schema(description = "The status it goes to: one the current one leads to") VisitStatus status,
            @Schema(description = "Its note, up to 300 letters; empty for none") String note) {

        public static final JsonCodec<VisitEventFields> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, VisitEventFields value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("status");
                VisitStatus.CODEC.write(out, value.status);
                out.name("note");
                Codecs.STRING.write(out, value.note);
                out.endObject();
            }

            @Override
            public VisitEventFields read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                VisitStatus status = null;
                String note = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "status" -> status = VisitStatus.CODEC.read(in);
                    case "note" -> note = Codecs.STRING.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new VisitEventFields(status, note);
            }
        };
    }
}
