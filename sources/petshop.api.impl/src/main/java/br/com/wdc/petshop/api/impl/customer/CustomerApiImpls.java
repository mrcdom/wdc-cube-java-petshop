package br.com.wdc.petshop.api.impl.customer;

import br.com.wdc.framework.api.server.ApiRegistry;
import br.com.wdc.petshop.api.customer.CepGet;
import br.com.wdc.petshop.api.customer.CustomerCreate;
import br.com.wdc.petshop.api.customer.CustomerDelete;
import br.com.wdc.petshop.api.customer.CustomerFacetsGet;
import br.com.wdc.petshop.api.customer.CustomerGet;
import br.com.wdc.petshop.api.customer.CustomerHistoryGet;
import br.com.wdc.petshop.api.customer.CustomerPetQuery;
import br.com.wdc.petshop.api.customer.CustomerQuery;
import br.com.wdc.petshop.api.customer.CustomerUpdate;

/** The implementations of the subject {@code customer}. */
public final class CustomerApiImpls {

    private CustomerApiImpls() {
    }

    public static ApiRegistry register(ApiRegistry registry) {
        return registry.register(CepGet.CONTRACT, new CepGetImpl())
                .register(CustomerQuery.CONTRACT, new CustomerQueryImpl())
                .register(CustomerFacetsGet.CONTRACT, new CustomerFacetsGetImpl())
                .register(CustomerGet.CONTRACT, new CustomerGetImpl())
                .register(CustomerCreate.CONTRACT, new CustomerCreateImpl())
                .register(CustomerUpdate.CONTRACT, new CustomerUpdateImpl())
                .register(CustomerDelete.CONTRACT, new CustomerDeleteImpl())
                .register(CustomerHistoryGet.CONTRACT, new CustomerHistoryGetImpl())
                .register(CustomerPetQuery.CONTRACT, new CustomerPetQueryImpl());
    }
}
