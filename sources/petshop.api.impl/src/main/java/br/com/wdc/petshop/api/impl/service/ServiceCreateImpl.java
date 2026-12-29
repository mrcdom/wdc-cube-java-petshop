package br.com.wdc.petshop.api.impl.service;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.service.ServiceCreate;
import br.com.wdc.petshop.api.service.ServiceStructs.ServiceRow;
import br.com.wdc.petshop.domain.service.Service;

/** Registers a service; with no color, its category's. */
public final class ServiceCreateImpl implements ApiCall<ServiceCreate, ServiceRow> {

    private final ApiContext context;

    private final Repos repos;

    ServiceCreateImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public ServiceRow run(ServiceCreate action) {
        this.context.requireRole(ServiceCreate.ROLES);
        var services = this.repos.services();
        var service = AuxServiceFieldsReader.read(action.fields(), new Service());
        services.insert(service);
        return AuxServiceRows.rowOf(new AuxServiceLookup(this.repos).find(service.id()));
    }
}
