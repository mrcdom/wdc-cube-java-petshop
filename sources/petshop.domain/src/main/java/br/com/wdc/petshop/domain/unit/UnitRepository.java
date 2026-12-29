package br.com.wdc.petshop.domain.unit;

import static br.com.wdc.framework.domain.projection.ProjectionValues.PV;

import java.util.concurrent.atomic.AtomicReference;

import br.com.wdc.framework.domain.repository.Repository;

public interface UnitRepository extends Repository<Unit, UnitCriteria, Long> {

    AtomicReference<UnitRepository> BEAN = new AtomicReference<>();

    /** What a read brings when the criteria does not say: every field of the unit. */
    @Override
    default Unit newProjection() {
        return new Unit()
                .withId(PV.i64)
                .withName(PV.str)
                .withCity(PV.str)
                .withState(PV.str)
                .withLatitude(PV.f64)
                .withLongitude(PV.f64)
                .withMonthlyGoal(PV.i64);
    }

    /** Lookup by key; {@code null} projects {@link #newProjection()}. {@code null} when there is no such unit. */
    @Override
    default Unit fetchById(Long unitId, Unit projection) {
        if (unitId == null) {
            return null;
        }
        var found = fetch(new UnitCriteria()
                .withUnitId(unitId)
                .withProjection(projection != null ? projection : newProjection()), 0, 1);
        return found.isEmpty() ? null : found.get(0);
    }
}
