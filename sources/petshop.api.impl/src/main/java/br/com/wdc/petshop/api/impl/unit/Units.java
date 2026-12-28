package br.com.wdc.petshop.api.impl.unit;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.regex.Pattern;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.impl.UserUnits;
import br.com.wdc.petshop.api.unit.UnitStructs;
import br.com.wdc.petshop.api.unit.UnitStructs.DayHours;
import br.com.wdc.petshop.api.unit.UnitStructs.UnitDetail;
import br.com.wdc.petshop.api.unit.UnitStructs.UnitFields;
import br.com.wdc.petshop.domain.unit.Unit;
import br.com.wdc.petshop.domain.unit.UnitHoliday;
import br.com.wdc.petshop.domain.unit.UnitHours;
import br.com.wdc.petshop.domain.unit.UnitRepository;

/** What the subject's actions share: a unit of the user's, its detail, and a save read from what was sent. */
final class Units {

    private static final Pattern TIME = Pattern.compile("([01]\\d|2[0-3]):[0-5]\\d");

    private static final int WEEKDAYS = 7;

    private Units() {
    }

    /** A unit with what its save writes. */
    static Unit projection() {
        var pv = ProjectionValues.INSTANCE;
        return new Unit().withId(pv.i64)
                .withName(pv.str)
                .withCity(pv.str)
                .withState(pv.str)
                .withMonthlyGoal(pv.i64)
                .withHours(pv.singletonList(new UnitHours().withWeekday(pv.i32)
                        .withOpensAt(LocalTime.MIN)
                        .withClosesAt(LocalTime.MIN), null))
                .withHolidays(pv.singletonList(new UnitHoliday().withDay(LocalDate.MIN), null));
    }

    /** What a save writes: its name, goal, hours and holidays. */
    static Unit saveProjection() {
        var pv = ProjectionValues.INSTANCE;
        var all = projection();
        return new Unit().withId(pv.i64)
                .withName(pv.str)
                .withMonthlyGoal(pv.i64)
                .withHours(all.hours())
                .withHolidays(all.holidays());
    }

    /** One of the user's units; otherwise, not found or not theirs. */
    static Unit ofUser(Long unitId, ApiContext context) {
        var unit = unitId == null ? null
                : UnitRepository.BEAN.get()
                        .fetchById(unitId, projection());
        if (unit == null) {
            throw new ApiException(UnitStructs.Error.UNIT_NOT_FOUND);
        }
        if (!UserUnits.of(context)
                .contains(unit.id())) {
            throw new ApiException(UnitStructs.Error.UNIT_NOT_YOURS);
        }
        return unit;
    }

    /** The unit's detail: a weekday each from Sunday, the holidays in order. */
    static UnitDetail detailOf(Unit unit) {
        var hours = new ArrayList<DayHours>();
        for (var weekday = 0; weekday < WEEKDAYS; weekday++) {
            var day = weekday;
            var open = unit.hours() == null ? null
                    : unit.hours()
                            .stream()
                            .filter(each -> each.weekday() != null && each.weekday() == day)
                            .findFirst()
                            .orElse(null);
            hours.add(open == null ? new DayHours(day, null, null)
                    : new DayHours(day, hhmm(open.opensAt()), hhmm(open.closesAt())));
        }
        var holidays = unit.holidays() == null ? List.<String>of()
                : unit.holidays()
                        .stream()
                        .map(UnitHoliday::day)
                        .sorted()
                        .map(LocalDate::toString)
                        .toList();
        return new UnitDetail(unit.id(), unit.name(), unit.city(), unit.state(), unit.monthlyGoal(), hours,
                holidays);
    }

    /** The save, every field read and checked, into the unit's key. */
    static Unit read(UnitFields fields, Long unitId) {
        if (fields == null) {
            throw new ApiException(UnitStructs.Error.INVALID_NAME);
        }
        var name = fields.name() == null ? "" : fields.name()
                .strip();
        if (name.length() < 2 || name.length() > 40) {
            throw new ApiException(UnitStructs.Error.INVALID_NAME);
        }
        if (fields.monthlyGoal() == null || fields.monthlyGoal() < 0) {
            throw new ApiException(UnitStructs.Error.INVALID_GOAL);
        }
        return new Unit().withId(unitId)
                .withName(name)
                .withMonthlyGoal(fields.monthlyGoal())
                .withHours(hoursOf(fields.hours()))
                .withHolidays(holidaysOf(fields.holidays()));
    }

    private static List<UnitHours> hoursOf(List<DayHours> days) {
        if (days == null || days.size() != WEEKDAYS) {
            throw new ApiException(UnitStructs.Error.INVALID_HOURS, Map.of("day", "-"));
        }
        var hours = new ArrayList<UnitHours>();
        var seen = new TreeSet<Integer>();
        for (var day : days) {
            var weekday = day == null ? null : day.weekday();
            if (weekday == null || weekday < 0 || weekday >= WEEKDAYS || !seen.add(weekday)) {
                throw new ApiException(UnitStructs.Error.INVALID_HOURS, Map.of("day", "-"));
            }
            if (day.opensAt() == null && day.closesAt() == null) {
                continue;
            }
            var opens = timeOf(day.opensAt());
            var closes = timeOf(day.closesAt());
            if (opens == null || closes == null || !opens.isBefore(closes)) {
                throw new ApiException(UnitStructs.Error.INVALID_HOURS, Map.of("day", String.valueOf(weekday)));
            }
            hours.add(new UnitHours().withWeekday(weekday)
                    .withOpensAt(opens)
                    .withClosesAt(closes));
        }
        return hours;
    }

    private static List<UnitHoliday> holidaysOf(List<String> days) {
        var holidays = new TreeSet<LocalDate>();
        for (var day : days == null ? List.<String>of() : days) {
            try {
                holidays.add(LocalDate.parse(day == null ? "" : day.strip()));
            } catch (DateTimeParseException e) {
                throw new ApiException(UnitStructs.Error.INVALID_HOLIDAY);
            }
        }
        return holidays.stream()
                .map(day -> new UnitHoliday().withDay(day))
                .toList();
    }

    private static LocalTime timeOf(String text) {
        return text == null || !TIME.matcher(text)
                .matches() ? null : LocalTime.parse(text);
    }

    private static String hhmm(LocalTime time) {
        return time == null ? null : "%02d:%02d".formatted(time.getHour(), time.getMinute());
    }
}
