package br.com.wdc.petshop.api.impl.service;

import static br.com.wdc.framework.domain.projection.ProjectionValues.PV;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.petshop.api.impl.Blocks;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.service.ServicePriceUpdate;
import br.com.wdc.petshop.api.service.ServiceStructs;
import br.com.wdc.petshop.api.service.ServiceStructs.ServiceRow;
import br.com.wdc.petshop.domain.AnimalSize;
import br.com.wdc.petshop.domain.service.Service;
import br.com.wdc.petshop.domain.service.ServiceCriteria;
import br.com.wdc.petshop.domain.service.ServicePrice;
import br.com.wdc.petshop.domain.service.ServiceRepository;

/** Saves the services' table: each service's four prices and, when given, its minutes, every line checked before any is written. */
public final class ServicePriceUpdateImpl implements ApiCall<ServicePriceUpdate, List<ServiceRow>> {

    private final ApiContext context;

    private final Repos repos;

    ServicePriceUpdateImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public List<ServiceRow> run(ServicePriceUpdate action) {
        this.context.requireRole(ServicePriceUpdate.ROLES);
        var services = this.repos.services();
        var table = action.table() == null || action.table()
                .services() == null ? List.<ServiceStructs.ServicePrices>of()
                        : action.table()
                                .services();
        var projection = new Service()
                .withId(PV.i64)
                .withPrices(PV.singletonList(new ServicePrice()
                        .withSize(AnimalSize.M)
                        .withCents(PV.i32), null));
        // the minutes are written only for a line that gives them
        var withMinutes = new Service()
                .withId(PV.i64)
                .withPrices(projection.prices())
                .withMinutes(PV.i32);
        record Change(Service before, Service after, Service projection) {
        }
        // the services as they were, in one query; each entry then checked in its order
        var before = byId(services, table.stream()
                .filter(entry -> entry != null && entry.id() != null)
                .map(ServiceStructs.ServicePrices::id)
                .toList(), withMinutes);
        var changes = new ArrayList<Change>();
        for (var entry : table) {
            var was = entry == null || entry.id() == null ? null : before.get(entry.id());
            if (was == null) {
                throw new ApiException(ServiceStructs.Error.SERVICE_NOT_FOUND);
            }
            var after = new Service()
                    .withId(was.id())
                    .withPrices(AuxServiceFieldsReader.pricesOf(entry.prices()));
            if (entry.minutes() != null) {
                after.withMinutes(AuxServiceFieldsReader.minutesOf(entry.minutes()));
            }
            changes.add(new Change(was, after, entry.minutes() == null ? projection : withMinutes));
        }
        for (var change : changes) {
            services.update(change.after(), change.before(), change.projection());
        }
        // and as they are now, in one query, in the table's order
        var after = byId(services, changes.stream()
                .map(change -> change.before()
                        .id())
                .toList(), services.newProjection());
        var rows = changes.stream()
                .map(change -> AuxServiceRows.rowOf(after.get(change.before()
                        .id())))
                .toList();
        return List.copyOf(rows);
    }

    /** The services of {@code ids}, read with {@code projection}, by key. */
    private static Map<Long, Service> byId(ServiceRepository services, List<Long> ids, Service projection) {
        var found = new HashMap<Long, Service>();
        Blocks.ofKeys(ids.stream()
                .distinct()
                .toList(), block -> services.fetch(new ServiceCriteria()
                        .withServiceId(serviceId -> serviceId.in(block))
                        .withProjection(projection)))
                .forEach(service -> found.put(service.id(), service));
        return found;
    }
}
