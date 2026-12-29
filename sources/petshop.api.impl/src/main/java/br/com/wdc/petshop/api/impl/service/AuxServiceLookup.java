package br.com.wdc.petshop.api.impl.service;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.service.ServiceStructs;
import br.com.wdc.petshop.domain.service.Service;
import br.com.wdc.petshop.domain.service.ServiceRepository;

/** Finds a service, in the request's ambient; {@code SERVICE_NOT_FOUND} when there is none. */
final class AuxServiceLookup {

    private final ServiceRepository services;

    AuxServiceLookup(Repos repos) {
        this.services = repos.services();
    }

    /** The service's row; {@code SERVICE_NOT_FOUND} when there is no such service. */
    Service find(Long serviceId) {
        var service = serviceId == null ? null : this.services.fetchById(serviceId, this.services.newProjection());
        if (service == null) {
            throw new ApiException(ServiceStructs.Error.SERVICE_NOT_FOUND);
        }
        return service;
    }
}
