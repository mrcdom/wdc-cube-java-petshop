package br.com.wdc.petshop.api.impl.visit;

import java.util.ArrayList;
import java.util.List;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.impl.UserUnits;
import br.com.wdc.petshop.api.visit.OpeningHoursQuery;
import br.com.wdc.petshop.api.visit.OpeningHoursQuery.OpeningDay;
import br.com.wdc.petshop.api.visit.VisitStructs;

/** A unit's hours on each day of a range: its weekday's, none on a holiday. */
public final class OpeningHoursQueryImpl implements ApiImpl<OpeningHoursQuery, List<OpeningDay>> {

    @Override
    public List<OpeningDay> run(OpeningHoursQuery action, ApiContext context) {
        context.requireUser();
        var unitId = UserUnits.chosen(action.unitId(), context, VisitStructs.Error.UNIT_NOT_YOURS);
        var range = AuxVisitFieldsReader.range(action.from(), action.to(), VisitStructs.MAX_RANGE_DAYS, context);
        var unit = new AuxVisitLookup(PetshopAmbients.of(context)).unit(unitId);
        var days = new ArrayList<OpeningDay>();
        for (var day = range[0]; !day.isAfter(range[1]); day = day.plusDays(1)) {
            var hours = AuxSlotCheck.openHours(unit, day);
            days.add(hours == null ? new OpeningDay(day.toString(), null, null)
                    : new OpeningDay(day.toString(), clock(hours.opens()), clock(hours.closes())));
        }
        return days;
    }

    private static String clock(int minutes) {
        return String.format("%02d:%02d", minutes / 60, minutes % 60);
    }
}
