package br.com.wdc.petshop.api.impl.service;

import br.com.wdc.framework.api.server.ApiRegistry;
import br.com.wdc.petshop.api.service.ServiceQuery;

/** The implementations of the subject {@code service}. */
public final class ServiceApiImpls {

    private ServiceApiImpls() {
    }

    public static ApiRegistry register(ApiRegistry registry) {
        return registry.register(ServiceQuery.CONTRACT, new ServiceQueryImpl());
    }
}
