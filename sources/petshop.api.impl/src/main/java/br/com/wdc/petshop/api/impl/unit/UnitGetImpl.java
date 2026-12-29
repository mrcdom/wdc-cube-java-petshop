package br.com.wdc.petshop.api.impl.unit;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.petshop.api.unit.UnitGet;
import br.com.wdc.petshop.api.unit.UnitStructs.UnitDetail;

/** One of the user's units, with its hours and holidays. */
public final class UnitGetImpl implements ApiCall<UnitGet, UnitDetail> {

    private final ApiContext context;

    UnitGetImpl(ApiContext context) {
        this.context = context;
    }

    @Override
    public UnitDetail run(UnitGet action) {
        this.context.requireUser();
        return AuxUnitRows.detailOf(new AuxUnitLookup(this.context).find(action.unitId()));
    }
}
