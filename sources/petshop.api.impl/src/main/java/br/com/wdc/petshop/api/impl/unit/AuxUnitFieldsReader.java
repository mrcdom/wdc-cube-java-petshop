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
import br.com.wdc.petshop.api.unit.UnitStructs;
import br.com.wdc.petshop.api.unit.UnitStructs.DayHours;
import br.com.wdc.petshop.api.unit.UnitStructs.UnitFields;
import br.com.wdc.petshop.domain.unit.Unit;
import br.com.wdc.petshop.domain.unit.UnitHoliday;
import br.com.wdc.petshop.domain.unit.UnitHours;

/** What a unit's save writes, read from what was sent: every field checked, the seven weekdays and the holidays. */
final class AuxUnitFieldsReader {

    private static final Pattern TIME = Pattern.compile("([01]\\d|2[0-3]):[0-5]\\d");

    static final int WEEKDAYS = 7;

    private AuxUnitFieldsReader() {
    }

    /** The save, every field read and checked, into the unit's key. */
    static Unit read(UnitFields fields, Long unitId) {
        if (fields == null) {
            throw new ApiException(UnitStructs.Error.INVALID_NAME);
        }
        var name = fields.name() == null ? ""
                : fields.name()
                        .strip();
        if (name.length() < 2 || name.length() > 40) {
            throw new ApiException(UnitStructs.Error.INVALID_NAME);
        }
        if (fields.monthlyGoal() == null || fields.monthlyGoal() < 0) {
            throw new ApiException(UnitStructs.Error.INVALID_GOAL);
        }
        return new Unit()
                .withId(unitId)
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
            hours.add(new UnitHours()
                    .withWeekday(weekday)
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
            } catch (DateTimeParseException _) {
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
}
