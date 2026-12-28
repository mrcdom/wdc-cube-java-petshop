package br.com.wdc.petshop.api.impl.cash;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.cash.CashRegisterGet;
import br.com.wdc.petshop.api.cash.CashStructs.CashSummary;

/** A register of the caller's units. */
public final class CashRegisterGetImpl implements ApiImpl<CashRegisterGet, CashSummary> {

    @Override
    public CashSummary run(CashRegisterGet action, ApiContext context) {
        context.requireUser();
        return AuxCashRows.summaryOf(new AuxCashLookup(context).find(action.registerId()));
    }
}
