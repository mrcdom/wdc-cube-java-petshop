package br.com.wdc.petshop.api.impl.customer;

import br.com.wdc.framework.api.server.ApiRegistry;
import br.com.wdc.petshop.api.customer.CepGet;
import br.com.wdc.petshop.api.customer.CustomerQuery;

/** The implementations of the subject {@code customer}. */
public final class CustomerApiImpls {

    private CustomerApiImpls() {
    }

    public static ApiRegistry register(ApiRegistry registry) {
        return registry.register(CepGet.CONTRACT, new CepGetImpl())
                .register(CustomerQuery.CONTRACT, new CustomerQueryImpl());
    }
}
