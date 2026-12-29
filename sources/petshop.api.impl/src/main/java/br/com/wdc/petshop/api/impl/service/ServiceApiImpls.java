package br.com.wdc.petshop.api.impl.service;

import br.com.wdc.framework.api.server.ApiRegistry;
import br.com.wdc.petshop.api.service.ServiceCategoryQuery;
import br.com.wdc.petshop.api.service.ServiceCreate;
import br.com.wdc.petshop.api.service.ServicePriceUpdate;
import br.com.wdc.petshop.api.service.ServiceQuery;
import br.com.wdc.petshop.api.service.ServiceUpdate;

/** The implementations of the subject {@code service}. */
public final class ServiceApiImpls {

    private ServiceApiImpls() {
    }

    public static ApiRegistry register(ApiRegistry registry) {
        return registry.register(ServiceQuery.CONTRACT, ServiceQueryImpl::new)
                .register(ServiceCategoryQuery.CONTRACT, ServiceCategoryQueryImpl::new)
                .register(ServiceCreate.CONTRACT, ServiceCreateImpl::new)
                .register(ServiceUpdate.CONTRACT, ServiceUpdateImpl::new)
                .register(ServicePriceUpdate.CONTRACT, ServicePriceUpdateImpl::new);
    }
}
