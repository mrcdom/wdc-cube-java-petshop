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
        return registry.register(ServiceQuery.CONTRACT, new ServiceQueryImpl())
                .register(ServiceCategoryQuery.CONTRACT, new ServiceCategoryQueryImpl())
                .register(ServiceCreate.CONTRACT, new ServiceCreateImpl())
                .register(ServiceUpdate.CONTRACT, new ServiceUpdateImpl())
                .register(ServicePriceUpdate.CONTRACT, new ServicePriceUpdateImpl());
    }
}
