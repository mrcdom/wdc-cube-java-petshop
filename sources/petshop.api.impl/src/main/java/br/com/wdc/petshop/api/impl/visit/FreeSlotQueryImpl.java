package br.com.wdc.petshop.api.impl.visit;

import static br.com.wdc.framework.domain.projection.ProjectionValues.PV;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.petshop.api.impl.Repos;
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

/**
 * The free times for services on a day, every {@link VisitStructs#SLOT_MINUTES} minutes: of each one of the team that
 * provides them who works at the unit on the day (or of the one asked for), within the unit's hours, after now, and
 * clear of their other visits (the reception has no conflicts). None when the unit is closed.
 */
public final class FreeSlotQueryImpl implements ApiCall<FreeSlotQuery, List<FreeSlot>> {

    /** The most staff a team has. */
    private static final int MOST_STAFF = 1000;

    private final ApiContext context;

    private final Repos repos;

    FreeSlotQueryImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public List<FreeSlot> run(FreeSlotQuery action) {
        this.context.requireUser();
        var unitId = UserUnits.chosen(action.unitId(), this.context, VisitStructs.Error.UNIT_NOT_YOURS);
        var date = AuxVisitFieldsReader.day(action.date(), "date", this.context.today());
        var services = new AuxVisitFieldsReader(this.repos).services(action.serviceIds());
        var minutes = services.stream()
                .mapToInt(Service::minutes)
                .sum();
        var team = services.get(0)
                .category()
                .handledBy();
        var hours = AuxSlotCheck.openHours(new AuxVisitLookup(this.repos).unit(unitId), date);
        if (hours == null) {
            return List.of();
        }
        var slots = new ArrayList<FreeSlot>();
        for (var user : staffOf(team, unitId, action.professionalId())) {
            if (AuxSlotCheck.workUnitOf(user, date) == unitId) {
                slots.addAll(slotsOf(user, team, date, hours, minutes));
            }
        }
        return slots;
    }

    /** The team's people at the unit, or the one professional asked, with the units they work at. */
    private List<User> staffOf(Profile team, long unitId, Long professionalId) {
        var criteria = new UserCriteria()
                .withProfile(team)
                .withUnitId(unitId)
                .withProjection(new User()
                        .withId(PV.i64)
                        .withName(PV.str)
                        .withProfile(Profile.MANAGER)
                        .withUnits(PV.singletonList(new Unit().withId(PV.i64), new UnitCriteria())));
        if (professionalId != null) {
            criteria.withUserId(professionalId);
        }
        return this.repos.users()
                .fetch(criteria, 0, MOST_STAFF);
    }

    /**
     * The professional's free slots that day, every {@value VisitStructs#SLOT_MINUTES} minutes of the hours open, from
     * now on: a slot that holds the services' minutes and meets no visit of theirs (the front desk's are never busy).
     */
    private List<FreeSlot> slotsOf(User user, Profile team, LocalDate date, AuxSlotCheck.OpenHours hours, int minutes) {
        var now = LocalDateTime.now(this.context.clock());
        var busy = team == Profile.RECEPTIONIST ? List.<AuxSlotCheck.Busy>of()
                : new AuxSlotCheck(this.repos).busyOf(user.id(), date);
        var slots = new ArrayList<FreeSlot>();
        for (var t = hours.opens(); t + minutes <= hours.closes(); t += VisitStructs.SLOT_MINUTES) {
            var start = date.atStartOfDay()
                    .plusMinutes(t);
            var end = start.plusMinutes(minutes);
            if (start.isAfter(now) && AuxSlotCheck.overlapping(busy, start, end, null) == null) {
                slots.add(new FreeSlot(user.id(), Objects.requireNonNullElse(user.name(), ""), AuxVisitRows.MINUTE
                        .format(start), AuxVisitRows.MINUTE.format(end)));
            }
        }
        return slots;
    }
}
