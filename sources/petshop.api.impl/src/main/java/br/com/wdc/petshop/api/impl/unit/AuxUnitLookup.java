package br.com.wdc.petshop.api.impl.unit;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.impl.UserUnits;
import br.com.wdc.petshop.api.unit.UnitStructs;
import br.com.wdc.petshop.domain.unit.Unit;
import br.com.wdc.petshop.domain.unit.UnitRepository;

/** Finds one of the caller's units: {@code UNIT_NOT_FOUND}, or {@code UNIT_NOT_YOURS}. */
final class AuxUnitLookup {

    private final ApiContext context;

    private final UnitRepository units;

    AuxUnitLookup(ApiContext context) {
        this.context = context;
        this.units = Repos.of(context)
                .units();
    }

    /** One of the user's units; otherwise, not found or not theirs. */
    Unit find(Long unitId) {
        var unit = unitId == null ? null
                : this.units.fetchById(unitId, AuxUnitRows.projection());
        if (unit == null) {
            throw new ApiException(UnitStructs.Error.UNIT_NOT_FOUND);
        }
        if (!UserUnits.of(this.context)
                .contains(unit.id())) {
            throw new ApiException(UnitStructs.Error.UNIT_NOT_YOURS);
        }
        return unit;
    }
}
