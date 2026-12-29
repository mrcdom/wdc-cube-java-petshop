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
        return registry.register(CashRegisterQuery.CONTRACT, CashRegisterQueryImpl::new)
                .register(CashRegisterGet.CONTRACT, CashRegisterGetImpl::new)
                .register(CashRegisterCreate.CONTRACT, CashRegisterCreateImpl::new)
                .register(CashMovementCreate.CONTRACT, CashMovementCreateImpl::new)
                .register(CashRegisterClose.CONTRACT, CashRegisterCloseImpl::new);
    }
}
