package br.com.wdc.petshop.api.unit;

import java.util.List;
import java.util.Set;

import br.com.wdc.framework.api.ApiError;
import br.com.wdc.framework.api.JsonCodec;
import br.com.wdc.framework.api.JsonRecord;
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

        /**
         * Hours that are not the seven weekdays, or a day that does not open before it closes (its param {@code day}).
         */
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
     * @param id          the unit's key
     * @param name        its name
     * @param city        its city
     * @param state       its state's two letters
     * @param monthlyGoal its sales goal for a month, in cents
     * @param hours       its hours, a weekday each from Sunday
     * @param holidays    its holidays, YYYY-MM-DD, in order
     */
    @Schema(description = "A unit of the chain, with its hours and holidays")
    @JsonRecord
    public record UnitDetail(
            @Schema(description = "The unit's key") Long id,
            @Schema(description = "Its name") String name,
            @Schema(description = "Its city") String city,
            @Schema(description = "Its state's two letters") String state,
            @Schema(description = "Its sales goal for a month, in cents") Long monthlyGoal,
            @Schema(description = "Its hours, a weekday each from Sunday") List<DayHours> hours,
            @Schema(description = "Its holidays, YYYY-MM-DD, in order") List<String> holidays) {

        public static final JsonCodec<UnitDetail> CODEC = UnitStructsUnitDetailCodec.INSTANCE;
    }

    /**
     * A weekday's hours
     *
     * @param weekday  0 is Sunday
     * @param opensAt  HH:MM; null when it is closed
     * @param closesAt HH:MM; null when it is closed
     */
    @Schema(description = "A weekday's hours")
    @JsonRecord
    public record DayHours(
            @Schema(description = "0 is Sunday") Integer weekday,
            @Schema(description = "HH:MM; null when it is closed") String opensAt,
            @Schema(description = "HH:MM; null when it is closed") String closesAt) {

        public static final JsonCodec<DayHours> CODEC = UnitStructsDayHoursCodec.INSTANCE;
    }

    /**
     * What a unit's save writes: every field
     *
     * @param name        its name, 2 to 40 letters
     * @param monthlyGoal its goal, in cents, not negative
     * @param hours       its hours: the seven weekdays, each closed or opening before it closes
     * @param holidays    its holidays, YYYY-MM-DD
     */
    @Schema(description = "What a unit's save writes: every field")
    @JsonRecord
    public record UnitFields(
            @Schema(description = "Its name, 2 to 40 letters") String name,
            @Schema(description = "Its goal, in cents, not negative") Long monthlyGoal,
            @Schema(description = "Its hours: the seven weekdays, each closed or opening before it closes") List<DayHours> hours,
            @Schema(description = "Its holidays, YYYY-MM-DD") List<String> holidays) {

        public static final JsonCodec<UnitFields> CODEC = UnitStructsUnitFieldsCodec.INSTANCE;
    }
}
