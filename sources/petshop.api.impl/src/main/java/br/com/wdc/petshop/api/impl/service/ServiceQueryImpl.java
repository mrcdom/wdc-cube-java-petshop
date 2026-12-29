package br.com.wdc.petshop.api.impl.service;

import java.util.List;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.petshop.api.impl.Codes;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.service.ServiceQuery;
import br.com.wdc.petshop.api.service.ServiceStructs.ServiceRow;
import br.com.wdc.petshop.domain.service.Service;
import br.com.wdc.petshop.domain.service.ServiceCategory;
import br.com.wdc.petshop.domain.service.ServiceCriteria;

/** The services of the catalog, for any member of the staff: by category, then by name in the request's language. */
public final class ServiceQueryImpl implements ApiCall<ServiceQuery, List<ServiceRow>> {

    /** The most services the catalog has. */
    static final int MOST = 1000;

    private final ApiContext context;

    private final Repos repos;

    ServiceQueryImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public List<ServiceRow> run(ServiceQuery action) {
        this.context.requireUser();
        var services = this.repos.services();
        var criteria = new ServiceCriteria();
        criteria.withCategory(Codes.as(ServiceCategory.class, action.category()));
        return services.fetch(criteria.withProjection(services.newProjection()), 0, MOST)
                .stream()
                .sorted(java.util.Comparator.comparing(Service::id))
                .map(AuxServiceRows::rowOf)
                .toList();
    }
}
