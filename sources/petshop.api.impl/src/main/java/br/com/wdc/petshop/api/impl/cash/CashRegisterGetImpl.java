package br.com.wdc.petshop.api.impl.cash;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.petshop.api.cash.CashRegisterGet;
import br.com.wdc.petshop.api.cash.CashStructs.CashSummary;

/** A register of the caller's units. */
public final class CashRegisterGetImpl implements ApiCall<CashRegisterGet, CashSummary> {

    private final ApiContext context;

    CashRegisterGetImpl(ApiContext context) {
        this.context = context;
    }

    @Override
    public CashSummary run(CashRegisterGet action) {
        this.context.requireUser();
        return AuxCashRows.summaryOf(new AuxCashLookup(this.context).find(action.registerId()));
    }
}
