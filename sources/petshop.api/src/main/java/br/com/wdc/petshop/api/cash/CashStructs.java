package br.com.wdc.petshop.api.cash;

import java.util.List;
import java.util.Set;

import br.com.wdc.framework.api.ApiError;
import br.com.wdc.framework.api.Codecs;
import br.com.wdc.framework.api.JsonCodec;
import br.com.wdc.framework.api.JsonRecord;
import br.com.wdc.framework.api.ParamType;
import br.com.wdc.petshop.api.sale.SaleStructs.PaymentMethod;
import br.com.wdc.petshop.api.user.UserStructs.Profile;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * What more than one action of the subject {@code cash} uses: who operates a register, its errors and a register's
 * summary.
 */
public final class CashStructs {

    /** Who opens, moves and closes the registers. */
    public static final Set<Profile> OPERATORS = Set.of(Profile.MANAGER, Profile.CASHIER);

    private CashStructs() {
    }

    /** Money put into or taken from a register. */
    @Schema(description = "Money put into or taken from a register")
    public enum CashMovementKind {

        /** Taken out. */
        WITHDRAWAL,

        /** Put in. */
        TOP_UP;

        public static final JsonCodec<CashMovementKind> CODEC = Codecs.enumOf(CashMovementKind::valueOf);

        public static final ParamType<CashMovementKind> PARAM = ParamType.enumOf(values(), CashMovementKind::valueOf);
    }

    /** The failures of the subject {@code cash}. */
    public enum Error implements ApiError {

        /** No such register in the user's units. */
        REGISTER_NOT_FOUND(404, "No such cash register."),

        /** A unit not among the user's. */
        UNIT_NOT_YOURS(403, "The unit is not one of the user's."),

        /** A register for the unit's today exists already. */
        ALREADY_OPEN(409, "Today's register is open already."),

        /** A movement or a closing of a closed register. */
        ALREADY_CLOSED(409, "The register is closed already."),

        /** An opening, movement or count out of range. */
        INVALID_AMOUNT(400, "An amount out of range."),

        /** A withdrawal over the cash expected. */
        WITHDRAWAL_TOO_HIGH(409, "The withdrawal is more than the drawer holds."),

        /** A closing with draft sales on the day, not forced (its param {@code count}). */
        DRAFT_SALES(409, "The day has draft sales.");

        private final int status;

        private final String message;

        Error(int status, String message) {
            this.status = status;
            this.message = message;
        }

        @Override
        public String subject() {
            return "cash";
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
     * A unit's cash register of a day, with the day's totals
     *
     * @param id         the register's key
     * @param unitId     its unit
     * @param unitName   its unit's name
     * @param date       its day, YYYY-MM-DD
     * @param opening    the change it opened with, in cents
     * @param movements  its withdrawals and top-ups, in their order
     * @param closing    what was counted at the closing, in cents; null while open
     * @param difference counted less expected, in cents; null while open
     * @param saleCount  the sales paid at it
     * @param byMethod   what each method brought in, in the methods' order
     * @param cashSales  what the sales brought in cash, in cents
     * @param expected   the cash the drawer should hold: the opening, plus the cash sales and the top-ups, less the
     *                   withdrawals
     */
    @Schema(description = "A unit's cash register of a day, with the day's totals")
    @JsonRecord
    public record CashSummary(
            @Schema(description = "The register's key") Long id,
            @Schema(description = "Its unit") Long unitId,
            @Schema(description = "Its unit's name") String unitName,
            @Schema(description = "Its day, YYYY-MM-DD") String date,
            @Schema(description = "The change it opened with, in cents") Integer opening,
            @Schema(description = "Its withdrawals and top-ups, in their order") List<Movement> movements,
            @Schema(description = "What was counted at the closing, in cents; null while open") Integer closing,
            @Schema(description = "Counted less expected, in cents; null while open") Integer difference,
            @Schema(description = "The sales paid at it") Integer saleCount,
            @Schema(description = "What each method brought in, in the methods' order") List<MethodTotal> byMethod,
            @Schema(description = "What the sales brought in cash, in cents") Integer cashSales,
            @Schema(description = "The cash the drawer should hold: the opening, plus the cash sales and the top-ups, less the withdrawals") Integer expected) {

        public static final JsonCodec<CashSummary> CODEC = CashStructsCashSummaryCodec.INSTANCE;
    }

    /**
     * A movement of a register's cash
     *
     * @param kind   taken out or put in
     * @param amount in cents
     * @param at     when, YYYY-MM-DDTHH:MM
     * @param note   what it was for; empty for nothing said
     */
    @Schema(description = "A movement of a register's cash")
    @JsonRecord
    public record Movement(
            @Schema(description = "Taken out or put in") CashMovementKind kind,
            @Schema(description = "In cents") Integer amount,
            @Schema(description = "When, YYYY-MM-DDTHH:MM") String at,
            @Schema(description = "What it was for; empty for nothing said") String note) {

        public static final JsonCodec<Movement> CODEC = CashStructsMovementCodec.INSTANCE;
    }

    /**
     * What a method brought in
     *
     * @param method the method
     * @param amount in cents
     */
    @Schema(description = "What a method brought in")
    @JsonRecord
    public record MethodTotal(
            @Schema(description = "The method") PaymentMethod method,
            @Schema(description = "In cents") Integer amount) {

        public static final JsonCodec<MethodTotal> CODEC = CashStructsMethodTotalCodec.INSTANCE;
    }
}
