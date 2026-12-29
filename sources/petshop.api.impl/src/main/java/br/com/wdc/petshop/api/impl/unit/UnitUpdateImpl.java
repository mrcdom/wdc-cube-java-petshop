package br.com.wdc.petshop.api.impl.unit;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.unit.UnitStructs.UnitDetail;
import br.com.wdc.petshop.api.unit.UnitUpdate;

/** Saves one of the manager's units: its name, goal, hours and holidays, every field. */
public final class UnitUpdateImpl implements ApiImpl<UnitUpdate, UnitDetail> {

    @Override
    public UnitDetail run(UnitUpdate action, ApiContext context) {
        var repos = Repos.of(context);
        context.requireRole(UnitUpdate.ROLES);
        var stored = new AuxUnitLookup(context).find(action.unitId());
        var changed = AuxUnitFieldsReader.read(action.fields(), stored.id());
        var units = repos.units();
        units.update(changed, stored, AuxUnitRows.saveProjection());
        return AuxUnitRows.detailOf(units.fetchById(stored.id(), AuxUnitRows.projection()));
    }
}
