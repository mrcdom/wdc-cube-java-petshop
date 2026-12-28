package br.com.wdc.petshop.api.impl.unit;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.unit.UnitStructs.DayHours;
import br.com.wdc.petshop.api.unit.UnitStructs.UnitDetail;
import br.com.wdc.petshop.domain.unit.Unit;
import br.com.wdc.petshop.domain.unit.UnitHoliday;
import br.com.wdc.petshop.domain.unit.UnitHours;

/** A unit mapped: the projections the actions read and write it with, and its detail, a weekday each from Sunday. */
final class AuxUnitRows {

    private AuxUnitRows() {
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

    /** The unit's detail: a weekday each from Sunday, the holidays in order. */
    static UnitDetail detailOf(Unit unit) {
        var hours = new ArrayList<DayHours>();
        for (var weekday = 0; weekday < AuxUnitFieldsReader.WEEKDAYS; weekday++) {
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

    private static String hhmm(LocalTime time) {
        return time == null ? null : "%02d:%02d".formatted(time.getHour(), time.getMinute());
    }
}
