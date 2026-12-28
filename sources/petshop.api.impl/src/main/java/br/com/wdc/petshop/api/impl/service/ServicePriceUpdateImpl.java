package br.com.wdc.petshop.api.impl.service;

import java.util.ArrayList;
import java.util.List;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.service.ServicePriceUpdate;
import br.com.wdc.petshop.api.service.ServiceStructs;
import br.com.wdc.petshop.api.service.ServiceStructs.ServiceRow;
import br.com.wdc.petshop.domain.AnimalSize;
import br.com.wdc.petshop.domain.service.Service;
import br.com.wdc.petshop.domain.service.ServicePrice;
import br.com.wdc.petshop.domain.service.ServiceRepository;

/** Saves the price table: each service's four prices, every one checked before any is written. */
public final class ServicePriceUpdateImpl implements ApiImpl<ServicePriceUpdate, List<ServiceRow>> {

    @Override
    public List<ServiceRow> run(ServicePriceUpdate action, ApiContext context) {
        context.requireRole(ServicePriceUpdate.ROLES);
        var services = ServiceRepository.BEAN.get()
                .with(PetshopAmbients.of(context));
        var table = action.table() == null || action.table()
                .services() == null ? List.<ServiceStructs.ServicePrices>of()
                        : action.table()
                                .services();
        var pv = ProjectionValues.INSTANCE;
        var projection = new Service().withId(pv.i64)
                .withPrices(pv.singletonList(new ServicePrice().withSize(AnimalSize.M)
                        .withCents(pv.i32), null));
        record Change(Service before, Service after) {
        }
        var changes = new ArrayList<Change>();
        for (var entry : table) {
            var before = entry == null || entry.id() == null ? null : services.fetchById(entry.id(), projection);
            if (before == null) {
                throw new ApiException(ServiceStructs.Error.SERVICE_NOT_FOUND);
            }
            changes.add(new Change(before, new Service().withId(before.id())
                    .withPrices(AuxServiceFieldsReader.pricesOf(entry.prices()))));
        }
        var rows = new ArrayList<ServiceRow>();
        for (var change : changes) {
            services.update(change.after(), change.before(), projection);
            rows.add(AuxServiceRows.rowOf(new AuxServiceLookup(PetshopAmbients.of(context)).find(change.before()
                    .id())));
        }
        return List.copyOf(rows);
    }
}
