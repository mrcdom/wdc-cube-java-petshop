package br.com.wdc.petshop.api.impl.unit;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.unit.UnitGet;
import br.com.wdc.petshop.api.unit.UnitStructs.UnitDetail;

/** One of the user's units, with its hours and holidays. */
public final class UnitGetImpl implements ApiImpl<UnitGet, UnitDetail> {

    @Override
    public UnitDetail run(UnitGet action, ApiContext context) {
        context.requireUser();
        return AuxUnitRows.detailOf(new AuxUnitLookup(context).find(action.unitId()));
    }
}
