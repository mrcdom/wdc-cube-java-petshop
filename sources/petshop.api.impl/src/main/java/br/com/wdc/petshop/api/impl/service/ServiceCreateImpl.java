package br.com.wdc.petshop.api.impl.service;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.service.ServiceCreate;
import br.com.wdc.petshop.api.service.ServiceStructs.ServiceRow;
import br.com.wdc.petshop.domain.service.Service;
import br.com.wdc.petshop.domain.service.ServiceRepository;

/** Registers a service; with no color, its category's. */
public final class ServiceCreateImpl implements ApiImpl<ServiceCreate, ServiceRow> {

    @Override
    public ServiceRow run(ServiceCreate action, ApiContext context) {
        context.requireRole(ServiceCreate.ROLES);
        var services = ServiceRepository.BEAN.get()
                .with(PetshopAmbients.of(context));
        var service = AuxServiceFieldsReader.read(action.fields(), new Service());
        services.insert(service);
        return AuxServiceRows.rowOf(new AuxServiceLookup(PetshopAmbients.of(context)).find(service.id()));
    }
}
