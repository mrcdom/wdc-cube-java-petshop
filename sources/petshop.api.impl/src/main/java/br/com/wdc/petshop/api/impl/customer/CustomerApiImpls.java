package br.com.wdc.petshop.api.impl.customer;

import br.com.wdc.framework.api.server.ApiRegistry;
import br.com.wdc.petshop.api.customer.CepGet;
import br.com.wdc.petshop.api.customer.CustomerCreate;
import br.com.wdc.petshop.api.customer.CustomerDelete;
import br.com.wdc.petshop.api.customer.CustomerFacetsGet;
import br.com.wdc.petshop.api.customer.CustomerGet;
import br.com.wdc.petshop.api.customer.CustomerHistoryGet;
import br.com.wdc.petshop.api.customer.CustomerQuery;
import br.com.wdc.petshop.api.customer.CustomerUpdate;

/** The implementations of the subject {@code customer}. */
public final class CustomerApiImpls {

    private CustomerApiImpls() {
    }

    public static ApiRegistry register(ApiRegistry registry) {
        return registry.register(CepGet.CONTRACT, CepGetImpl::new)
                .register(CustomerQuery.CONTRACT, CustomerQueryImpl::new)
                .register(CustomerFacetsGet.CONTRACT, CustomerFacetsGetImpl::new)
                .register(CustomerGet.CONTRACT, CustomerGetImpl::new)
                .register(CustomerCreate.CONTRACT, CustomerCreateImpl::new)
                .register(CustomerUpdate.CONTRACT, CustomerUpdateImpl::new)
                .register(CustomerDelete.CONTRACT, CustomerDeleteImpl::new)
                .register(CustomerHistoryGet.CONTRACT, CustomerHistoryGetImpl::new);
    }
}
