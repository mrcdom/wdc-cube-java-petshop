package br.com.wdc.petshop.presentation.presenter.restricted.schedule;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.IntStream;

import br.com.wdc.framework.cube.Download;
import br.com.wdc.petshop.api.service.ServiceStructs.CategoryRow;
import br.com.wdc.petshop.api.service.ServiceStructs.ServiceCategory;
import br.com.wdc.petshop.api.user.UserQuery.UserRow;
import br.com.wdc.petshop.api.user.UserStructs.Profile;
import br.com.wdc.petshop.api.visit.OpeningHoursQuery.OpeningDay;
import br.com.wdc.petshop.api.visit.VisitStructs;
import br.com.wdc.petshop.api.visit.VisitStructs.VisitRow;
import br.com.wdc.petshop.api.visit.VisitStructs.VisitStatus;
import br.com.wdc.petshop.i18n.Collation;
import br.com.wdc.petshop.presentation.IsoTimes;
import br.com.wdc.petshop.presentation.presenter.restricted.schedule.ScheduleScope.Card;
import br.com.wdc.petshop.presentation.presenter.restricted.schedule.ScheduleScope.Column;
import br.com.wdc.petshop.presentation.presenter.restricted.schedule.ScheduleScope.KindOption;
import br.com.wdc.petshop.presentation.presenter.restricted.schedule.ScheduleScope.ProfessionalOption;

/**
 * The schedule's grid, with no state and no actions: the days a view shows, the columns with their cards in lanes, the
 * boarding apart, the reminders, the grid's hours and the filters' options; and a visit moved by a drop. The presenter
 * writes what it answers into the scope.
 */
final class ScheduleBoard {

    /** The grid's step, in minutes: a drop snaps to it. */
    static final int SLOT_MINUTES = VisitStructs.SLOT_MINUTES;

    /** The visits in the order they start. */
    private static final Comparator<VisitRow> BY_START = Comparator.comparing(visit -> IsoTimes.moment(visit
            .start()));

    /** The profiles that are the schedule's columns. */
    static final List<Profile> STAFF = List.of(Profile.VETERINARIAN, Profile.GROOMER);

    /** The columns' order of the profiles. */
    private static final Map<Profile, Integer> PROFILE_ORDER = Map.of(Profile.VETERINARIAN, 0, Profile.GROOMER, 1,
            Profile.RECEPTIONIST, 2, Profile.MANAGER, 3, Profile.CASHIER, 4);

    private ScheduleBoard() {
    }

    /** What the schedule asks: the unit, the days, the filters, and today (the reminders' days). */
    record Query(long unitId, LocalDate from, LocalDate to, Long professionalId, ServiceCategory kind,
            LocalDate today) {
    }

    /** What a load brings: the visits asked for, the reminders, the days' hours. */
    record Loaded(Query query, List<VisitRow> visits, List<VisitRow> reminders, List<OpeningDay> hours) {

        /** The same, with a visit replaced (or added, when it falls in the days asked). */
        Loaded with(VisitRow visit) {
            var day = IsoTimes.moment(visit.start())
                    .toLocalDate();
            var known = this.visits.stream()
                    .anyMatch(each -> each.id()
                            .equals(visit.id()));
            var asked = !day.isBefore(this.query.from()) && !day.isAfter(this.query.to());
            List<VisitRow> visits;
            if (known) {
                visits = swap(this.visits, visit);
            } else {
                visits = asked ? append(this.visits, visit) : this.visits;
            }
            return new Loaded(this.query, visits, swap(this.reminders, visit), this.hours);
        }

        private static List<VisitRow> swap(List<VisitRow> rows, VisitRow visit) {
            return rows.stream()
                    .map(each -> each.id()
                            .equals(visit.id()) ? visit : each)
                    .toList();
        }

        private static List<VisitRow> append(List<VisitRow> rows, VisitRow visit) {
            var more = new ArrayList<>(rows);
            more.add(visit);
            return List.copyOf(more);
        }
    }

    /** The grid as the scope shows it. */
    record Board(int dayStart, int dayEnd, int total, int cancelled, List<Column> columns, List<Card> lodging,
            List<Card> reminders) {
    }

    /** The days a view shows from a day: the day, or its week from Monday to Sunday. */
    static List<LocalDate> daysOf(LocalDate date, ScheduleSpan view) {
        if (view != ScheduleSpan.WEEK) {
            return List.of(date);
        }
        var monday = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        return IntStream.range(0, 7)
                .mapToObj(monday::plusDays)
                .toList();
    }

    /** A visit's end in minutes from midnight of its start's day (a boarding that crosses the day ends at 24:00). */
    static int endMinuteOf(VisitRow visit) {
        var end = IsoTimes.moment(visit.end());
        return end.toLocalDate()
                .equals(IsoTimes.moment(visit.start())
                        .toLocalDate()) ? IsoTimes.minuteOf(end.toLocalTime()) : 24 * 60;
    }

    /**
     * The lane of each interval, and how many lanes its group takes, as calendars place them: each goes to the first
     * free lane; a group chained by overlaps splits the width by the lanes it used. In the order given: {lane, lanes}.
     */
    static int[][] lanesOf(List<int[]> items) {
        var order = IntStream.range(0, items.size())
                .boxed()
                .sorted(Comparator.<Integer>comparingInt(i -> items.get(i)[0])
                        .thenComparing(i -> -items.get(i)[1]))
                .toList();
        var places = new int[items.size()][];
        var group = new ArrayList<Integer>();
        var laneEnds = new ArrayList<Integer>();
        var groupEnd = Integer.MIN_VALUE;
        for (var index : order) {
            var item = items.get(index);
            if (item[0] >= groupEnd) {
                for (var member : group) {
                    places[member][1] = laneEnds.size();
                }
                group.clear();
                laneEnds.clear();
                groupEnd = item[1];
            } else {
                groupEnd = Math.max(groupEnd, item[1]);
            }
            places[index] = new int[] { take(laneEnds, item), 1 };
            group.add(index);
        }
        for (var member : group) {
            places[member][1] = laneEnds.size();
        }
        return places;
    }

    /** The first lane free when the item starts, else a new one; the lane now ends with the item. */
    private static int take(List<Integer> laneEnds, int[] item) {
        for (var i = 0; i < laneEnds.size(); i++) {
            if (laneEnds.get(i) <= item[0]) {
                laneEnds.set(i, item[1]);
                return i;
            }
        }
        laneEnds.add(item[1]);
        return laneEnds.size() - 1;
    }

    /** The grid with the data at hand. */
    static Board boardOf(Loaded loaded, ScheduleSpan view, List<UserRow> users, Me me,
            Function<VisitRow, Card> cardOf) {
        var query = loaded.query();
        var days = daysOf(query.from(), view);
        var shown = loaded.visits()
                .stream()
                .filter(visit -> visit.status() != VisitStatus.CANCELLED)
                .toList();
        var timed = shown.stream()
                .filter(visit -> visit.category() != ServiceCategory.BOARDING)
                .toList();
        var lodging = shown.stream()
                .filter(visit -> visit.category() == ServiceCategory.BOARDING)
                .toList();
        var columns = new ArrayList<Column>();
        if (view == ScheduleSpan.WEEK) {
            for (var day : days) {
                var iso = day.toString();
                var guests = (int) lodging.stream()
                        .filter(visit -> visit.start()
                                .startsWith(iso))
                        .count();
                columns.add(new Column("d" + iso, iso, null, iso, null, day.equals(query.today()), closed(loaded, iso),
                        guests, cardsOf(timed.stream()
                                .filter(visit -> visit.start()
                                        .startsWith(iso))
                                .toList(), cardOf)));
            }
        } else {
            var iso = days.get(0)
                    .toString();
            for (var person : staffOf(users, query, timed, me)) {
                columns.add(new Column("p" + person.id(), person.name(), person.profile(), iso, person.id(), false,
                        closed(loaded, iso), 0, cardsOf(timed.stream()
                                .filter(visit -> Objects.equals(visit.professionalId(), person.id()))
                                .toList(), cardOf)));
            }
        }
        var open = loaded.hours()
                .stream()
                .filter(day -> day.opensAt() != null)
                .toList();
        var dayStart = open.stream()
                .mapToInt(day -> IsoTimes.minuteOf(IsoTimes.time(day.opensAt())))
                .min()
                .orElse(8 * 60);
        var dayEnd = open.stream()
                .mapToInt(day -> IsoTimes.minuteOf(IsoTimes.time(day.closesAt())))
                .max()
                .orElse(18 * 60);
        return new Board(dayStart, dayEnd, shown.size(), loaded.visits()
                .size() - shown.size(), List.copyOf(columns), view == ScheduleSpan.WEEK ? List.of()
                        : lodging.stream()
                                .sorted(BY_START)
                                .map(cardOf)
                                .toList(),
                loaded.reminders()
                        .stream()
                        .filter(visit -> visit.status() == VisitStatus.SCHEDULED)
                        .sorted(BY_START)
                        .map(cardOf)
                        .toList());
    }

    private static boolean closed(Loaded loaded, String day) {
        return loaded.hours()
                .stream()
                .noneMatch(each -> each.day()
                        .equals(day) && each.opensAt() != null);
    }

    /** A column's cards, by start, each in its lane. */
    private static List<Card> cardsOf(List<VisitRow> visits, Function<VisitRow, Card> cardOf) {
        var sorted = visits.stream()
                .sorted(BY_START)
                .toList();
        var places = lanesOf(sorted.stream()
                .map(visit -> new int[] { IsoTimes.minuteOf(visit.start()), endMinuteOf(visit) })
                .toList());
        var cards = new ArrayList<Card>();
        for (var i = 0; i < sorted.size(); i++) {
            var card = cardOf.apply(sorted.get(i));
            card.lane = places[i][0];
            card.lanes = places[i][1];
            cards.add(card);
        }
        return List.copyOf(cards);
    }

    /** Who is looking, and in which language: a groomer sees their own column. */
    record Me(Long id, Profile profile, String language) {
    }

    /** Veterinarians, then groomers, ...; within a profile, by name. */
    static Comparator<UserRow> byProfileAndName(String language) {
        var collator = Collation.of(language);
        return Comparator.comparing((UserRow user) -> PROFILE_ORDER.getOrDefault(user.profile(), 9))
                .thenComparing(UserRow::name, collator);
    }

    /**
     * The day's columns: who works at the unit alone (and who has a visit there that day), or the professional filtered
     * by; a groomer, their own.
     */
    static List<UserRow> staffOf(List<UserRow> users, Query query, List<VisitRow> visits, Me me) {
        if (me.profile() == Profile.GROOMER) {
            return users.stream()
                    .filter(user -> Objects.equals(user.id(), me.id()))
                    .toList();
        }
        var busy = new HashSet<Long>();
        visits.forEach(visit -> busy.add(visit.professionalId()));
        return users.stream()
                .filter(user -> query.professionalId() != null ? Objects.equals(user.id(), query.professionalId())
                        : busy.contains(user.id()) || STAFF.contains(user.profile()) && user.unitIds()
                                .size() == 1 && user.unitIds()
                                        .get(0) == query.unitId())
                .sorted(byProfileAndName(me.language()))
                .toList();
    }

    /** The professional filter's options: who works at the unit. */
    static List<ProfessionalOption> professionalsOf(List<UserRow> users, long unitId, String language) {
        return users.stream()
                .filter(user -> STAFF.contains(user.profile()) && user.unitIds()
                        .contains(unitId))
                .sorted(byProfileAndName(language))
                .map(user -> new ProfessionalOption(user.id(), user.name(), user.profile()))
                .toList();
    }

    /** The kind filter's options: the categories, in their order. */
    static List<KindOption> kindsOf(List<CategoryRow> categories) {
        return categories.stream()
                .map(category -> new KindOption(category.id(), category.color()))
                .toList();
    }

    /** A card of a visit, without its lane. */
    static Card cardOf(VisitRow visit, Download picture, boolean canMove) {
        return new Card(visit.id(), visit.petId(), visit.petName(), visit.customerName(), visit.professionalName(),
                visit.serviceNames(), visit.start(), visit.end(), IsoTimes.minuteOf(visit.start()), endMinuteOf(visit),
                0, 1,
                visit.status(), visit.color(), visit.price(), visit.notes(), picture, canMove && visit.status()
                        .movable(),
                visit.status()
                        .next());
    }

    /**
     * The start of a visit dropped at a minute of a day: snapped to the step, and kept within the day; {@code null}
     * when it would not move.
     */
    static LocalDateTime droppedStart(VisitRow visit, LocalDate day, int minute, Long professionalId) {
        var duration = endMinuteOf(visit) - IsoTimes.minuteOf(visit.start());
        var snapped = Math.round(minute / (float) SLOT_MINUTES) * SLOT_MINUTES;
        // a visit longer than the day starts at midnight: the lower bound wins, which Math.clamp refuses
        var startMinute = Math.max(0, Math.min(snapped, 24 * 60 - duration)); // NOSONAR java:S6885
        var start = day.atStartOfDay()
                .plusMinutes(startMinute);
        var target = professionalId != null ? professionalId : visit.professionalId();
        // as moments: the text of one may carry its seconds
        var same = start.equals(IsoTimes.moment(visit.start())) && Objects.equals(target, visit.professionalId());
        return same ? null : start;
    }
}
