package br.com.wdc.petshop.api.impl.cash;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.cash.CashRegisterGet;
import br.com.wdc.petshop.api.cash.CashStructs.CashSummary;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.domain.cashregister.CashRegisterRepository;

/** A register of the caller's units. */
public final class CashRegisterGetImpl implements ApiImpl<CashRegisterGet, CashSummary> {

    @Override
    public CashSummary run(CashRegisterGet action, ApiContext context) {
        context.requireUser();
        return CashRows.summaryOf(CashRows.find(CashRegisterRepository.BEAN.get()
                .with(PetshopAmbients.of(context)), action.registerId(), context));
    }
}
