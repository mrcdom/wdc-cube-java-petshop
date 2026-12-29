package br.com.wdc.petshop.api.impl.service;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.service.ServiceCreate;
import br.com.wdc.petshop.api.service.ServiceStructs.ServiceRow;
import br.com.wdc.petshop.domain.service.Service;

/** Registers a service; with no color, its category's. */
public final class ServiceCreateImpl implements ApiImpl<ServiceCreate, ServiceRow> {

    @Override
    public ServiceRow run(ServiceCreate action, ApiContext context) {
        var repos = Repos.of(context);
        context.requireRole(ServiceCreate.ROLES);
        var services = repos.services();
        var service = AuxServiceFieldsReader.read(action.fields(), new Service());
        services.insert(service);
        return AuxServiceRows.rowOf(new AuxServiceLookup(repos).find(service.id()));
    }
}
