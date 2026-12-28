package br.com.wdc.petshop.api.impl.service;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.service.ServiceStructs.ServiceRow;
import br.com.wdc.petshop.api.service.ServiceUpdate;
import br.com.wdc.petshop.domain.service.Service;
import br.com.wdc.petshop.domain.service.ServiceRepository;

/** Changes a service's registration: every field; the name in the request's language. */
public final class ServiceUpdateImpl implements ApiImpl<ServiceUpdate, ServiceRow> {

    @Override
    public ServiceRow run(ServiceUpdate action, ApiContext context) {
        context.requireRole(ServiceUpdate.ROLES);
        var services = ServiceRepository.BEAN.get()
                .with(PetshopAmbients.of(context));
        var current = new AuxServiceLookup(PetshopAmbients.of(context)).find(action.serviceId());
        var changed = AuxServiceFieldsReader.read(action.fields(), new Service().withId(current.id()));
        services.update(changed, current, services.newProjection());
        return AuxServiceRows.rowOf(new AuxServiceLookup(PetshopAmbients.of(context)).find(current.id()));
    }
}
