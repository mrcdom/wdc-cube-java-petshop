package br.com.wdc.petshop.api.impl.visit;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.impl.UserUnits;
import br.com.wdc.petshop.api.visit.FreeSlotQuery;
import br.com.wdc.petshop.api.visit.FreeSlotQuery.FreeSlot;
import br.com.wdc.petshop.api.visit.VisitStructs;
import br.com.wdc.petshop.domain.security.Profile;
import br.com.wdc.petshop.domain.service.Service;
import br.com.wdc.petshop.domain.unit.Unit;
import br.com.wdc.petshop.domain.unit.UnitCriteria;
import br.com.wdc.petshop.domain.user.User;
import br.com.wdc.petshop.domain.user.UserCriteria;
import br.com.wdc.petshop.domain.user.UserRepository;

/**
 * The free times for services on a day, every {@link VisitStructs#SLOT_MINUTES} minutes: of each one of the team that
 * provides them who works at the unit on the day (or of the one asked for), within the unit's hours, after now, and
 * clear of their other visits (the reception has no conflicts). None when the unit is closed.
 */
public final class FreeSlotQueryImpl implements ApiImpl<FreeSlotQuery, List<FreeSlot>> {

    /** The most staff a team has. */
    private static final int MOST_STAFF = 1000;

    @Override
    public List<FreeSlot> run(FreeSlotQuery action, ApiContext context) {
        context.requireUser();
        var unitId = UserUnits.chosen(action.unitId(), context, VisitStructs.Error.UNIT_NOT_YOURS);
        var date = AuxVisitFieldsReader.day(action.date(), "date", context.today());
        var ambient = PetshopAmbients.of(context);
        var services = new AuxVisitFieldsReader(ambient).services(action.serviceIds());
        var minutes = services.stream()
                .mapToInt(Service::minutes)
                .sum();
        var team = services.get(0)
                .category()
                .handledBy();
        var hours = AuxSlotCheck.openHours(new AuxVisitLookup(ambient).unit(unitId), date);
        if (hours == null) {
            return List.of();
        }
        var now = LocalDateTime.now(context.clock());
        var pv = ProjectionValues.INSTANCE;
        var criteria = new UserCriteria().withProfile(team)
                .withUnitId(unitId)
                .withProjection(new User().withId(pv.i64)
                        .withName(pv.str)
                        .withProfile(Profile.MANAGER)
                        .withUnits(pv.singletonList(new Unit().withId(pv.i64), new UnitCriteria())));
        if (action.professionalId() != null) {
            criteria.withUserId(action.professionalId());
        }
        var slots = new ArrayList<FreeSlot>();
        for (var user : UserRepository.BEAN.get()
                .fetch(criteria, 0, MOST_STAFF)) {
            if (AuxSlotCheck.workUnitOf(user, date) != unitId) {
                continue;
            }
            var busy = team != Profile.RECEPTIONIST ? new AuxSlotCheck(ambient).busyOf(user.id(), date)
                    : List.<AuxSlotCheck.Busy>of();
            for (var t = hours.opens(); t + minutes <= hours.closes(); t += VisitStructs.SLOT_MINUTES) {
                var start = date.atStartOfDay()
                        .plusMinutes(t);
                var end = start.plusMinutes(minutes);
                if (!start.isAfter(now) || AuxSlotCheck.overlapping(busy, start, end, null) != null) {
                    continue;
                }
                slots.add(
                        new FreeSlot(user.id(), Objects.requireNonNullElse(user.name(), ""), AuxVisitRows.MINUTE.format(
                                start), AuxVisitRows.MINUTE.format(end)));
            }
        }
        return slots;
    }
}
