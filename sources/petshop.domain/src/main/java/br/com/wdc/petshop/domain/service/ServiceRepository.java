package br.com.wdc.petshop.domain.service;

import static br.com.wdc.framework.domain.projection.ProjectionValues.PV;

import java.util.concurrent.atomic.AtomicReference;

import br.com.wdc.framework.domain.repository.Repository;
import br.com.wdc.petshop.domain.AmbientRepository;

/**
 * The services. The name is translated; the prices are owned (one per size, written with the service). Without
 * ordering, by key. A delete needs a criterion, and keeps a service a visit uses.
 */
public interface ServiceRepository
        extends Repository<Service, ServiceCriteria, Long>, AmbientRepository<ServiceRepository> {

    AtomicReference<ServiceRepository> BEAN = new AtomicReference<>();

    @Override
    default Service newProjection() {
        return new Service()
                .withId(PV.i64)
                .withCategory(ServiceCategory.BATH)
                .withName(PV.str)
                .withMinutes(PV.i32)
                .withPrices(PV.singletonList(new ServicePrice()
                        .withSize(br.com.wdc.petshop.domain.AnimalSize.M)
                        .withCents(PV.i32), null))
                .withColor(PV.str);
    }

    @Override
    default Service fetchById(Long serviceId, Service projection) {
        if (serviceId == null) {
            return null;
        }
        var found = fetch(new ServiceCriteria()
                .withServiceId(serviceId)
                .withProjection(projection != null ? projection : newProjection()), 0, 1);
        return found.isEmpty() ? null : found.get(0);
    }
}
