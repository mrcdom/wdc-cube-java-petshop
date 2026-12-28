package br.com.wdc.petshop.api.unit;

import java.util.List;
import java.util.Set;

import br.com.wdc.framework.api.ApiError;
import br.com.wdc.framework.api.Codecs;
import br.com.wdc.framework.api.JsonCodec;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectInput;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectOutput;
import br.com.wdc.petshop.api.user.UserStructs.Profile;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * What more than one action of the subject {@code unit} uses: who changes a unit, its errors, its detail and its save.
 */
public final class UnitStructs {

    /** Who changes a unit. */
    public static final Set<Profile> WRITERS = Set.of(Profile.MANAGER);

    private UnitStructs() {
    }

    /** The failures of the subject {@code unit}. */
    public enum Error implements ApiError {

        /** No such unit. */
        UNIT_NOT_FOUND(404, "No such unit."),

        /** A unit the user does not work at. */
        UNIT_NOT_YOURS(403, "The unit is not one of the user's."),

        /** A name missing or too long. */
        INVALID_NAME(400, "A unit's name has 2 to 40 letters."),

        /** A goal missing or negative. */
        INVALID_GOAL(400, "A goal is not negative."),

        /** Hours that are not the seven weekdays,
                or a day that does not open before it closes (its param {@code day}). */
        INVALID_HOURS(400, "Each weekday is closed, or opens before it closes."),

        /** A holiday that is no day. */
        INVALID_HOLIDAY(400, "A holiday is a day, YYYY-MM-DD.");

        private final int status;

        private final String message;

        Error(int status, String message) {
            this.status = status;
            this.message = message;
        }

        @Override
        public String subject() {
            return "unit";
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
     * A unit of the chain, with its hours and holidays
     *
     * @param id the unit's key
     * @param name its name
     * @param city its city
     * @param state its state's two letters
     * @param monthlyGoal its sales goal for a month, in cents
     * @param hours its hours, a weekday each from Sunday
     * @param holidays its holidays, YYYY-MM-DD, in order
     */
    @Schema(description = "A unit of the chain, with its hours and holidays")
    public record UnitDetail(
            @Schema(description = "The unit's key") Long id,
            @Schema(description = "Its name") String name,
            @Schema(description = "Its city") String city,
            @Schema(description = "Its state's two letters") String state,
            @Schema(description = "Its sales goal for a month, in cents") Long monthlyGoal,
            @Schema(description = "Its hours, a weekday each from Sunday") List<DayHours> hours,
            @Schema(description = "Its holidays, YYYY-MM-DD, in order") List<String> holidays) {

        public static final JsonCodec<UnitDetail> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, UnitDetail value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("id");
                Codecs.LONG.write(out, value.id);
                out.name("name");
                Codecs.STRING.write(out, value.name);
                out.name("city");
                Codecs.STRING.write(out, value.city);
                out.name("state");
                Codecs.STRING.write(out, value.state);
                out.name("monthlyGoal");
                Codecs.LONG.write(out, value.monthlyGoal);
                out.name("hours");
                Codecs.listOf(DayHours.CODEC).write(out, value.hours);
                out.name("holidays");
                Codecs.listOf(Codecs.STRING).write(out, value.holidays);
                out.endObject();
            }

            @Override
            public UnitDetail read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                Long id = null;
                String name = null;
                String city = null;
                String state = null;
                Long monthlyGoal = null;
                List<DayHours> hours = List.of();
                List<String> holidays = List.of();
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "id" -> id = Codecs.LONG.read(in);
                    case "name" -> name = Codecs.STRING.read(in);
                    case "city" -> city = Codecs.STRING.read(in);
                    case "state" -> state = Codecs.STRING.read(in);
                    case "monthlyGoal" -> monthlyGoal = Codecs.LONG.read(in);
                    case "hours" -> hours = Codecs.listOf(DayHours.CODEC).read(in);
                    case "holidays" -> holidays = Codecs.listOf(Codecs.STRING).read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new UnitDetail(id, name, city, state, monthlyGoal, hours, holidays);
            }
        };
    }

    /**
     * A weekday's hours
     *
     * @param weekday 0 is Sunday
     * @param opensAt HH:MM; null when it is closed
     * @param closesAt HH:MM; null when it is closed
     */
    @Schema(description = "A weekday's hours")
    public record DayHours(
            @Schema(description = "0 is Sunday") Integer weekday,
            @Schema(description = "HH:MM; null when it is closed") String opensAt,
            @Schema(description = "HH:MM; null when it is closed") String closesAt) {

        public static final JsonCodec<DayHours> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, DayHours value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("weekday");
                Codecs.INT.write(out, value.weekday);
                out.name("opensAt");
                Codecs.STRING.write(out, value.opensAt);
                out.name("closesAt");
                Codecs.STRING.write(out, value.closesAt);
                out.endObject();
            }

            @Override
            public DayHours read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                Integer weekday = null;
                String opensAt = null;
                String closesAt = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "weekday" -> weekday = Codecs.INT.read(in);
                    case "opensAt" -> opensAt = Codecs.STRING.read(in);
                    case "closesAt" -> closesAt = Codecs.STRING.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new DayHours(weekday, opensAt, closesAt);
            }
        };
    }

    /**
     * What a unit's save writes: every field
     *
     * @param name its name, 2 to 40 letters
     * @param monthlyGoal its goal, in cents, not negative
     * @param hours its hours: the seven weekdays, each closed or opening before it closes
     * @param holidays its holidays, YYYY-MM-DD
     */
    @Schema(description = "What a unit's save writes: every field")
    public record UnitFields(
            @Schema(description = "Its name, 2 to 40 letters") String name,
            @Schema(description = "Its goal, in cents, not negative") Long monthlyGoal,
            @Schema(description = "Its hours: the seven weekdays, each closed or opening before it closes")
                    List<DayHours> hours,
            @Schema(description = "Its holidays, YYYY-MM-DD") List<String> holidays) {

        public static final JsonCodec<UnitFields> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, UnitFields value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("name");
                Codecs.STRING.write(out, value.name);
                out.name("monthlyGoal");
                Codecs.LONG.write(out, value.monthlyGoal);
                out.name("hours");
                Codecs.listOf(DayHours.CODEC).write(out, value.hours);
                out.name("holidays");
                Codecs.listOf(Codecs.STRING).write(out, value.holidays);
                out.endObject();
            }

            @Override
            public UnitFields read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                String name = null;
                Long monthlyGoal = null;
                List<DayHours> hours = List.of();
                List<String> holidays = List.of();
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "name" -> name = Codecs.STRING.read(in);
                    case "monthlyGoal" -> monthlyGoal = Codecs.LONG.read(in);
                    case "hours" -> hours = Codecs.listOf(DayHours.CODEC).read(in);
                    case "holidays" -> holidays = Codecs.listOf(Codecs.STRING).read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new UnitFields(name, monthlyGoal, hours, holidays);
            }
        };
    }
}
