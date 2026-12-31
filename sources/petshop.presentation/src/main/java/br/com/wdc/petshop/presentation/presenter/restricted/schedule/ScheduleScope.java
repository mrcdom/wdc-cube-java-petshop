package br.com.wdc.petshop.presentation.presenter.restricted.schedule;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.cube.Download;
import br.com.wdc.framework.cube.ErrorProp;
import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.EventOf2;
import br.com.wdc.framework.cube.EventOf3;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.api.service.ServiceStructs.ServiceCategory;
import br.com.wdc.petshop.api.user.UserStructs.Profile;
import br.com.wdc.petshop.api.visit.VisitStructs.VisitStatus;
import br.com.wdc.petshop.i18n.Message;

/**
 * The schedule ({@link SchedulePresenter}): a day, a column per professional, or a week, a column per day; the visits
 * as cards placed by their times, the boarding of the day apart, the reminders of the visits of today and tomorrow not
 * confirmed. The view words the dates, the statuses, the kinds and the profiles.
 */
public class ScheduleScope extends Scope {

    public static final String CLASS_ID = "c750c4f89dc3";

    public final Prop<Boolean> loading = prop("loading", false);

    /** Why the schedule did not come. */
    public final ErrorProp<Message> error = errorProp("error");

    /** What did not go as asked (a rescheduling, a status refused), and why (kept: a failed navigation keeps it). */
    public final Prop<Message> noticeTitle = keptProp("noticeTitle", null);

    public final Prop<Message> notice = keptProp("notice", null);

    /** Today. */
    public final Prop<LocalDate> today = prop("today");

    /** The day shown; {@code null}: today. */
    public final Prop<LocalDate> date = prop("date");

    /** The days it shows. */
    public final Prop<ScheduleSpan> view = prop("view", ScheduleSpan.DAY);

    /** The professional filtered by; {@code null}: every one. */
    public final Prop<Long> professional = prop("professional");

    /** The kind filtered by; {@code null}: every one. */
    public final Prop<ServiceCategory> kind = prop("kind");

    /** The grid's first and last minute: the earliest opening and the latest closing of the days shown. */
    public final Prop<Integer> dayStart = prop("dayStart", 8 * 60);

    public final Prop<Integer> dayEnd = prop("dayEnd", 18 * 60);

    public final Prop<List<Column>> columns = prop("columns", List.of());

    /** The day's boarding, by start (the day view): the whole day, apart from the grid. */
    public final Prop<List<Card>> lodging = prop("lodging", List.of());

    /** The visits of today and tomorrow still to confirm, by start. */
    public final Prop<List<Card>> reminders = prop("reminders", List.of());

    public final Prop<Boolean> remindersOpen = prop("remindersOpen", false);

    public final Prop<List<ProfessionalOption>> professionals = prop("professionals", List.of());

    public final Prop<List<KindOption>> kinds = prop("kinds", List.of());

    /** The user filters by professional (a groomer sees their own schedule). */
    public final Prop<Boolean> canFilterProfessional = prop("canFilterProfessional", true);

    /** The user books. */
    public final Prop<Boolean> canCreate = prop("canCreate", false);

    /** The visits shown, and the cancelled ones left out. */
    public final Prop<Integer> total = prop("total", 0);

    public final Prop<Integer> cancelled = prop("cancelled", 0);

    /** A day; none for a text that is no day. */
    public final EventOf<LocalDate> onPickDate = eventOf(1, FormParam.asDate("p.date"));

    /** A day (or a week) forward, +1, or back, -1. */
    public final EventOf<Integer> onShift = eventOf(2, FormParam.asInt("p.direction"));

    public final Event onToday = event(3);

    /** day or week. */
    public final EventOf<ScheduleSpan> onPickView = eventOf(4, FormParam.asEnum("p.view", ScheduleSpan.class));

    /** A professional; none (or 0): every one. */
    public final EventOf<Long> onPickProfessional = eventOf(5, FormParam.asLong("p.professionalId"));

    /** A kind; none (or empty): every one. */
    public final EventOf<ServiceCategory> onPickKind = eventOf(6, FormParam.asEnum("p.kind", ServiceCategory.class));

    public final Event onNew = event(7);

    public final Event onRefresh = event(8);

    public final Event onToggleReminders = event(9);

    /** Opens a visit. */
    public final EventOf<Long> onOpen = eventOf(10, FormParam.asLong("p.visitId"));

    /** Moves a visit to a status it goes to. */
    public final EventOf2<Long, VisitStatus> onAdvance = eventOf2(11, FormParam.asLong("p.visitId"), FormParam.asEnum(
            "p.status", VisitStatus.class));

    /** A card dropped on a column, at a minute of the day (the view turns the place into it). */
    public final EventOf3<Long, String, Integer> onDrop = eventOf3(12, FormParam.asLong("p.visitId"),
            FormParam.asString(
                    "p.columnId"),
            FormParam.asInt("p.minute"));

    public final Event onDismissNotice = event(13);

    /** A visit, as a card of the schedule draws it */
    public static final class Card {

        /** The visit */
        public Long id;

        public Long petId;

        public String petName;

        public String customerName;

        public String professionalName;

        public List<String> serviceNames;

        /** YYYY-MM-DDTHH:MM */
        public String start;

        /** YYYY-MM-DDTHH:MM */
        public String end;

        /** Its start and end in minutes from midnight of its day: the card's place */
        public Integer startMinute;

        public Integer endMinute;

        /** Its lane among the column's cards it overlaps, from 0, and how many lanes they take */
        public Integer lane;

        public Integer lanes;

        /** SCHEDULED, CONFIRMED, IN_PROGRESS, READY, PICKED_UP or CANCELLED */
        public VisitStatus status;

        /** Its kind's color, #rrggbb */
        public String color;

        /** In cents */
        public Integer price;

        public String notes;

        /** The pet's picture */
        public Download picture;

        /** It may be dragged: it has not started, and the user reschedules */
        public Boolean movable;

        /** The statuses it goes to next, for its menu */
        public List<VisitStatus> steps;

        public Card() {
        }

        public Card(Long id, Long petId, String petName, String customerName, String professionalName,
                List<String> serviceNames, String start, String end, Integer startMinute, Integer endMinute,
                Integer lane, Integer lanes, VisitStatus status, String color, Integer price, String notes,
                Download picture, Boolean movable, List<VisitStatus> steps) {
            this.id = id;
            this.petId = petId;
            this.petName = petName;
            this.customerName = customerName;
            this.professionalName = professionalName;
            this.serviceNames = serviceNames;
            this.start = start;
            this.end = end;
            this.startMinute = startMinute;
            this.endMinute = endMinute;
            this.lane = lane;
            this.lanes = lanes;
            this.status = status;
            this.color = color;
            this.price = price;
            this.notes = notes;
            this.picture = picture;
            this.movable = movable;
            this.steps = steps;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Card that && Objects.equals(this.id, that.id)
                    && Objects.equals(this.petId, that.petId)
                    && Objects.equals(this.petName, that.petName)
                    && Objects.equals(this.customerName, that.customerName)
                    && Objects.equals(this.professionalName, that.professionalName)
                    && Objects.equals(this.serviceNames, that.serviceNames)
                    && Objects.equals(this.start, that.start)
                    && Objects.equals(this.end, that.end)
                    && Objects.equals(this.startMinute, that.startMinute)
                    && Objects.equals(this.endMinute, that.endMinute)
                    && Objects.equals(this.lane, that.lane)
                    && Objects.equals(this.lanes, that.lanes)
                    && Objects.equals(this.status, that.status)
                    && Objects.equals(this.color, that.color)
                    && Objects.equals(this.price, that.price)
                    && Objects.equals(this.notes, that.notes)
                    && Objects.equals(this.picture, that.picture)
                    && Objects.equals(this.movable, that.movable)
                    && Objects.equals(this.steps, that.steps);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.id, this.petId, this.petName, this.customerName, this.professionalName,
                    this.serviceNames, this.start, this.end, this.startMinute, this.endMinute, this.lane, this.lanes,
                    this.status, this.color, this.price, this.notes, this.picture, this.movable, this.steps);
        }
    }

    /** A column of the schedule: a professional on the day, or a day of the week */
    public static final class Column {

        /** p and the professional's key, or d and the day: what a card is dropped on */
        public String id;

        /** The professional's name; the day, YYYY-MM-DD, in the week */
        public String title;

        /** The professional's profile; null in the week */
        public Profile profile;

        /** YYYY-MM-DD */
        public String day;

        /** null in the week */
        public Long professionalId;

        public Boolean today;

        /** The unit is closed on the day */
        public Boolean closed;

        /** The day's boarding visits, in the week */
        public Integer guests;

        /** Its timed visits, by start */
        public List<Card> cards;

        public Column() {
        }

        public Column(String id, String title, Profile profile, String day, Long professionalId, Boolean today,
                Boolean closed, Integer guests, List<Card> cards) {
            this.id = id;
            this.title = title;
            this.profile = profile;
            this.day = day;
            this.professionalId = professionalId;
            this.today = today;
            this.closed = closed;
            this.guests = guests;
            this.cards = cards;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Column that && Objects.equals(this.id, that.id) && Objects.equals(this.title,
                    that.title) && Objects.equals(this.profile, that.profile)
                    && Objects.equals(this.day,
                            that.day)
                    && Objects.equals(this.professionalId,
                            that.professionalId)
                    && Objects.equals(this.today,
                            that.today)
                    && Objects.equals(this.closed,
                            that.closed)
                    && Objects.equals(this.guests,
                            that.guests)
                    && Objects.equals(this.cards, that.cards);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.id, this.title, this.profile, this.day, this.professionalId, this.today,
                    this.closed, this.guests, this.cards);
        }
    }

    /** A professional the schedule filters by */
    public static final class ProfessionalOption {

        public Long id;

        public String name;

        public Profile profile;

        public ProfessionalOption() {
        }

        public ProfessionalOption(Long id, String name, Profile profile) {
            this.id = id;
            this.name = name;
            this.profile = profile;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof ProfessionalOption that && Objects.equals(this.id,
                    that.id) && Objects.equals(this.name, that.name) && Objects.equals(this.profile, that.profile);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.id, this.name, this.profile);
        }
    }

    /** A kind of service the schedule filters by */
    public static final class KindOption {

        /** A services' category */
        public ServiceCategory id;

        public String color;

        public KindOption() {
        }

        public KindOption(ServiceCategory id, String color) {
            this.id = id;
            this.color = color;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof KindOption that && Objects.equals(this.id, that.id) && Objects.equals(this.color,
                    that.color);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.id, this.color);
        }
    }
}
