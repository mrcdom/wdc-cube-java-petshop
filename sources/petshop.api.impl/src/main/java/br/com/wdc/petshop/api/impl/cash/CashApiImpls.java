package br.com.wdc.petshop.api.impl.cash;

import br.com.wdc.framework.api.server.ApiRegistry;
import br.com.wdc.petshop.api.cash.CashMovementCreate;
import br.com.wdc.petshop.api.cash.CashRegisterClose;
import br.com.wdc.petshop.api.cash.CashRegisterCreate;
import br.com.wdc.petshop.api.cash.CashRegisterGet;
import br.com.wdc.petshop.api.cash.CashRegisterQuery;

/** The implementations of the subject {@code cash}. */
public final class CashApiImpls {

    private CashApiImpls() {
    }

    public static ApiRegistry register(ApiRegistry registry) {
        return registry.register(CashRegisterQuery.CONTRACT, new CashRegisterQueryImpl())
                .register(CashRegisterGet.CONTRACT, new CashRegisterGetImpl())
                .register(CashRegisterCreate.CONTRACT, new CashRegisterCreateImpl())
                .register(CashMovementCreate.CONTRACT, new CashMovementCreateImpl())
                .register(CashRegisterClose.CONTRACT, new CashRegisterCloseImpl());
    }
}
