package br.com.wdc.petshop.api.impl.visit;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.visit.VisitStructs;
import br.com.wdc.petshop.api.visit.VisitStructs.VisitRow;
import br.com.wdc.petshop.domain.PetshopAmbient;
import br.com.wdc.petshop.domain.security.Profile;
import br.com.wdc.petshop.domain.unit.Unit;
import br.com.wdc.petshop.domain.unit.UnitCriteria;
import br.com.wdc.petshop.domain.unit.UnitHoliday;
import br.com.wdc.petshop.domain.unit.UnitHours;
import br.com.wdc.petshop.domain.unit.UnitRepository;
import br.com.wdc.petshop.domain.user.User;
import br.com.wdc.petshop.domain.user.UserRepository;
import br.com.wdc.petshop.domain.visit.Visit;
import br.com.wdc.petshop.domain.visit.VisitCriteria;
import br.com.wdc.petshop.domain.visit.VisitRepository;

/**
 * Finds what the schedule's actions work on, in the request's ambient: a visit ({@code VISIT_NOT_FOUND} when there is
 * none), the visits of a criteria, a professional, a unit with its hours and holidays. Shared on purpose: the dashboard
 * reads today's visits and hours by it.
 */
public final class AuxVisitLookup {

    private final VisitRepository visits;

    public AuxVisitLookup(PetshopAmbient ambient) {
        this.visits = VisitRepository.BEAN.get()
                .with(ambient);
    }

    /** The visit's record; {@code VISIT_NOT_FOUND} when there is none. */
    Visit find(Long visitId) {
        var visit = visitId == null ? null
                : this.visits.fetchById(visitId, AuxVisitRows.recordProjection());
        if (visit == null) {
            throw new ApiException(VisitStructs.Error.VISIT_NOT_FOUND);
        }
        return visit;
    }

    /** The visit's row; {@code VISIT_NOT_FOUND} when there is none. */
    VisitRow row(Long visitId) {
        var visit = visitId == null ? null
                : this.visits.fetchById(visitId, AuxVisitRows.rowProjection());
        if (visit == null) {
            throw new ApiException(VisitStructs.Error.VISIT_NOT_FOUND);
        }
        return AuxVisitRows.rowOf(visit);
    }

    /**
     * The rows of every visit that matches, in the criteria's order: a bounded set (a week of a unit, the visits of some
     * keys), read at once; past the repositories' cap the fetch refuses.
     */
    public List<VisitRow> rows(VisitCriteria criteria) {
        return rows(criteria, 0);
    }

    /** The rows of the first {@code limit} visits that match, in the criteria's order ({@code 0}: every one, as above). */
    public List<VisitRow> rows(VisitCriteria criteria, int limit) {
        criteria.withProjection(AuxVisitRows.rowProjection());
        return this.visits.fetch(criteria, 0, limit)
                .stream()
                .map(AuxVisitRows::rowOf)
                .toList();
    }

    /** The user, with their profile and units; {@code PROFESSIONAL_MISSING} when there is none. */
    User professional(Long userId) {
        var pv = ProjectionValues.INSTANCE;
        var user = userId == null ? null
                : UserRepository.BEAN.get()
                        .fetchById(userId, new User().withId(pv.i64)
                                .withName(pv.str)
                                .withProfile(Profile.MANAGER)
                                .withUnits(pv.singletonList(new Unit().withId(pv.i64), new UnitCriteria())));
        if (user == null) {
            throw new ApiException(VisitStructs.Error.PROFESSIONAL_MISSING);
        }
        return user;
    }

    /** The unit with its hours and holidays. */
    public Unit unit(long unitId) {
        var pv = ProjectionValues.INSTANCE;
        return UnitRepository.BEAN.get()
                .fetchById(unitId, new Unit().withId(pv.i64)
                        .withHours(pv.singletonList(new UnitHours().withWeekday(pv.i32)
                                .withOpensAt(LocalTime.MIN)
                                .withClosesAt(LocalTime.MIN), null))
                        .withHolidays(pv.singletonList(new UnitHoliday().withDay(LocalDate.MIN), null)));
    }
}
