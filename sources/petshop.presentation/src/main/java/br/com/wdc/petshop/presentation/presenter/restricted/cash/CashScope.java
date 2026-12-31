package br.com.wdc.petshop.presentation.presenter.restricted.cash;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.cube.ErrorProp;
import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.FieldProp;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.api.cash.CashStructs.CashMovementKind;
import br.com.wdc.petshop.api.sale.SaleStructs.PaymentMethod;
import br.com.wdc.petshop.i18n.Message;

/**
 * The cash register of the unit being worked in ({@link CashPresenter}): the day's (open it, move its cash, close it)
 * and the history of the last 30 days. The view words and formats what it draws.
 */
public class CashScope extends Scope {

    /** Where the day's register is. */
    public enum RegisterStatus {

        /** None opened that day. */
        NO_REGISTER,

        /** Open: money comes in and goes out. */
        OPEN,

        /** Closed with its count. */
        CLOSED;
    }

    public static final String CLASS_ID = "7095c21b3c6c";

    /** The day shown. */
    public final Prop<LocalDate> day = prop("day");

    /** Today. */
    public final Prop<LocalDate> today = prop("today");

    public final Prop<Boolean> loading = prop("loading", false);

    /** Why the register did not come; the view offers to try again. */
    public final ErrorProp<Message> error = errorProp("error");

    /** NO_REGISTER, OPEN or CLOSED. */
    public final Prop<RegisterStatus> status = prop("status", RegisterStatus.NO_REGISTER);

    /** In cents, the day's register's. */
    public final Prop<Integer> opening = prop("opening", 0);

    public final Prop<Integer> cashSales = prop("cashSales", 0);

    public final Prop<Integer> topUps = prop("topUps", 0);

    public final Prop<Integer> withdrawals = prop("withdrawals", 0);

    public final Prop<Integer> expected = prop("expected", 0);

    /** {@code null} while open. */
    public final Prop<Integer> closing = prop("closing");

    /** {@code null} while open. */
    public final Prop<Integer> difference = prop("difference");

    public final Prop<Integer> saleCount = prop("saleCount", 0);

    /** What each method brought in, in the methods' order. */
    public final Prop<List<MethodLine>> methods = prop("methods", List.of());

    /** The withdrawals and top-ups, the newest first. */
    public final Prop<List<MovementLine>> movements = prop("movements", List.of());

    /** The registers of the last 30 days, the most recent first. */
    public final Prop<List<HistoryLine>> history = prop("history", List.of());

    /** The profile opens, moves and closes the register. */
    public final Prop<Boolean> canOperate = prop("canOperate", false);

    /** The opening amount, as typed. */
    public final FieldProp<String> openingText = field(FormParam.asString("openingText"), "200.00");

    /** Why the register did not open. */
    public final Prop<Message> openError = prop("openError");

    /** Shows another day's register; today's, for today. */
    public final EventOf<LocalDate> onSelectDate = eventOf(1, FormParam.asDate("p.date"));

    public final Event onToday = event(2);

    public final Event onOpenRegister = event(4);

    /** Opens the withdrawal and top-up dialog. */
    public final Event onMovement = event(5);

    /** Opens the closing's steps. */
    public final Event onCloseRegister = event(6);

    public final Event onRetry = event(7);

    /** What a method brought in. */
    public static final class MethodLine {

        /** CASH, PIX, DEBIT, CREDIT or ON_ACCOUNT. */
        public PaymentMethod method;

        /** In cents. */
        public Integer amount;

        public MethodLine() {
        }

        public MethodLine(PaymentMethod method, Integer amount) {
            this.method = method;
            this.amount = amount;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof MethodLine that && Objects.equals(this.method, that.method) && Objects.equals(
                    this.amount, that.amount);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.method, this.amount);
        }
    }

    /** A withdrawal or a top-up. */
    public static final class MovementLine {

        /** Its position in the register. */
        public String key;

        /** When, {@code YYYY-MM-DDTHH:MM}. */
        public String at;

        /** WITHDRAWAL or TOP_UP. */
        public CashMovementKind kind;

        /** In cents: negative for a withdrawal. */
        public Integer amount;

        public String note;

        public MovementLine() {
        }

        public MovementLine(String key, String at, CashMovementKind kind, Integer amount, String note) {
            this.key = key;
            this.at = at;
            this.kind = kind;
            this.amount = amount;
            this.note = note;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof MovementLine that && Objects.equals(this.key, that.key) && Objects.equals(
                    this.at, that.at) && Objects.equals(this.kind, that.kind)
                    && Objects.equals(this.amount,
                            that.amount)
                    && Objects.equals(this.note, that.note);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.key, this.at, this.kind, this.amount, this.note);
        }
    }

    /** A day's register in the history. */
    public static final class HistoryLine {

        /** Its day, {@code YYYY-MM-DD}. */
        public String date;

        public Boolean open;

        public Integer saleCount;

        /** In cents. */
        public Integer opening;

        public Integer expected;

        /** {@code null} while open. */
        public Integer closing;

        /** {@code null} while open. */
        public Integer difference;

        public HistoryLine() {
        }

        public HistoryLine(String date, Boolean open, Integer saleCount, Integer opening, Integer expected,
                Integer closing, Integer difference) {
            this.date = date;
            this.open = open;
            this.saleCount = saleCount;
            this.opening = opening;
            this.expected = expected;
            this.closing = closing;
            this.difference = difference;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof HistoryLine that && Objects.equals(this.date, that.date) && Objects.equals(
                    this.open, that.open) && Objects.equals(this.saleCount, that.saleCount)
                    && Objects.equals(
                            this.opening, that.opening)
                    && Objects.equals(this.expected, that.expected) && Objects
                            .equals(this.closing, that.closing)
                    && Objects.equals(this.difference,
                            that.difference);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.date, this.open, this.saleCount, this.opening, this.expected, this.closing,
                    this.difference);
        }
    }
}
