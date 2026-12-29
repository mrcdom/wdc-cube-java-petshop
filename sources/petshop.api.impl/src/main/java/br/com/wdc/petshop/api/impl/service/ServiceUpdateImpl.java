package br.com.wdc.petshop.api.impl.service;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.service.ServiceStructs.ServiceRow;
import br.com.wdc.petshop.api.service.ServiceUpdate;
import br.com.wdc.petshop.domain.service.Service;

/** Changes a service's registration: every field; the name in the request's language. */
public final class ServiceUpdateImpl implements ApiCall<ServiceUpdate, ServiceRow> {

    private final ApiContext context;

    private final Repos repos;

    ServiceUpdateImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public ServiceRow run(ServiceUpdate action) {
        this.context.requireRole(ServiceUpdate.ROLES);
        var services = this.repos.services();
        var current = new AuxServiceLookup(this.repos).find(action.serviceId());
        var changed = AuxServiceFieldsReader.read(action.fields(), new Service().withId(current.id()));
        services.update(changed, current, services.newProjection());
        return AuxServiceRows.rowOf(new AuxServiceLookup(this.repos).find(current.id()));
    }
}
