package br.com.wdc.petshop.api.impl.service;

import java.util.List;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.framework.domain.exception.InvalidRequestException;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.service.ServiceQuery;
import br.com.wdc.petshop.api.service.ServiceStructs.ServiceRow;
import br.com.wdc.petshop.domain.service.Service;
import br.com.wdc.petshop.domain.service.ServiceCategory;
import br.com.wdc.petshop.domain.service.ServiceCriteria;
import br.com.wdc.petshop.domain.service.ServiceRepository;

/** The services of the catalog, for any member of the staff: by category, then by name in the request's language. */
public final class ServiceQueryImpl implements ApiImpl<ServiceQuery, List<ServiceRow>> {

    /** The most services the catalog has. */
    static final int MOST = 1000;

    @Override
    public List<ServiceRow> run(ServiceQuery action, ApiContext context) {
        context.requireUser();
        var services = ServiceRepository.BEAN.get()
                .with(PetshopAmbients.of(context));
        var criteria = new ServiceCriteria();
        if (action.category() != null && !action.category()
                .isEmpty()) {
            try {
                criteria.withCategory(ServiceCategory.valueOf(action.category()));
            } catch (IllegalArgumentException wrong) {
                throw new InvalidRequestException("category: one of the services' categories");
            }
        }
        return services.fetch(criteria.withProjection(services.newProjection()), 0, MOST)
                .stream()
                .sorted(java.util.Comparator.comparing(Service::id))
                .map(AuxServiceRows::rowOf)
                .toList();
    }
}
