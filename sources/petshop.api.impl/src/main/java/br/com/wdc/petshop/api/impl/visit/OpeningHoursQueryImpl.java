package br.com.wdc.petshop.api.impl.visit;

import java.util.ArrayList;
import java.util.List;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.visit.OpeningHoursQuery;
import br.com.wdc.petshop.api.visit.OpeningHoursQuery.OpeningDay;

/** A unit's hours on each day of a range: its weekday's, none on a holiday. */
public final class OpeningHoursQueryImpl implements ApiImpl<OpeningHoursQuery, List<OpeningDay>> {

    @Override
    public List<OpeningDay> run(OpeningHoursQuery action, ApiContext context) {
        context.requireUser();
        var unitId = VisitRows.unitOf(action.unitId(), context);
        var range = VisitRows.range(action.from(), action.to(), context);
        var unit = VisitRows.unit(unitId);
        var days = new ArrayList<OpeningDay>();
        for (var day = range[0]; !day.isAfter(range[1]); day = day.plusDays(1)) {
            var hours = VisitRows.openHours(unit, day);
            days.add(hours == null ? new OpeningDay(day.toString(), null, null)
                    : new OpeningDay(day.toString(), clock(hours[0]), clock(hours[1])));
        }
        return days;
    }

    private static String clock(int minutes) {
        return String.format("%02d:%02d", minutes / 60, minutes % 60);
    }
}
