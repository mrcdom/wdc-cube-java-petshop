package br.com.wdc.petshop.domain.unit;

import java.util.concurrent.atomic.AtomicReference;

import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.framework.domain.repository.Repository;

public interface UnitRepository extends Repository<Unit, UnitCriteria, Long> {

    AtomicReference<UnitRepository> BEAN = new AtomicReference<>();

    /** What a read brings when the criteria does not say: every field of the unit. */
    @Override
    default Unit newProjection() {
        var pv = ProjectionValues.INSTANCE;
        return new Unit()
                .withId(pv.i64)
                .withName(pv.str)
                .withCity(pv.str)
                .withState(pv.str)
                .withLatitude(pv.f64)
                .withLongitude(pv.f64)
                .withMonthlyGoal(pv.i64);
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
