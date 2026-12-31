package br.com.wdc.petshop.presentation.presenter.restricted.settings;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.cube.ErrorProp;
import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.EventOf2;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.i18n.Message;

/** The store's hours and holidays ({@link HoursSectionPresenter}): a row per weekday, and the days it is closed. */
public class HoursSectionScope extends Scope {

    public static final String CLASS_ID = "f47d3e3614dd";

    public final Prop<Boolean> loading = prop("loading", true);

    public final Prop<Boolean> ready = prop("ready", false);

    public final ErrorProp<Message> error = errorProp("error");

    public final Event onRetry = event(1);

    /** How the last save went, and whether it failed (kept: a failed navigation keeps it). */
    public final Prop<Message> message = keptProp("message", null);

    public final Prop<Boolean> messageIsError = keptProp("messageIsError", false);

    public final Prop<Boolean> saving = prop("saving", false);

    /** The weekdays, from Sunday. */
    public final Prop<List<DayRow>> days = prop("days", List.of());

    /** The holidays, YYYY-MM-DD, in order. */
    public final Prop<List<String>> holidays = prop("holidays", List.of());

    /** A weekday open (1) or closed (0). */
    public final EventOf2<Integer, Integer> onSyncOpen = eventOf2(2, FormParam.asInt("p.weekday"), FormParam.asInt(
            "p.on"));

    /** A weekday's opening and closing as typed (HH:MM): a row's, so an event of two values, not a field. */
    public final EventOf2<Integer, String> onSyncStart = eventOf2(3, FormParam.asInt("p.weekday"), FormParam.asString(
            "p.time"));

    public final EventOf2<Integer, String> onSyncEnd = eventOf2(4, FormParam.asInt("p.weekday"), FormParam.asString(
            "p.time"));

    /** A day marked as a holiday, or no longer; none for a text that is no day (never 2026-13-45). */
    public final EventOf<LocalDate> onToggleHoliday = eventOf(5, FormParam.asDate("p.day"));

    public final Event onSave = event(6);

    /** A weekday's hours */
    public static final class DayRow {

        /** 0 is Sunday */
        public Integer weekday;

        public Boolean open;

        /** HH:MM, as typed */
        public String start;

        /** HH:MM, as typed */
        public String end;

        public DayRow() {
        }

        public DayRow(Integer weekday, Boolean open, String start, String end) {
            this.weekday = weekday;
            this.open = open;
            this.start = start;
            this.end = end;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof DayRow that && Objects.equals(this.weekday, that.weekday) && Objects.equals(
                    this.open, that.open) && Objects.equals(this.start, that.start)
                    && Objects.equals(this.end,
                            that.end);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.weekday, this.open, this.start, this.end);
        }
    }
}
