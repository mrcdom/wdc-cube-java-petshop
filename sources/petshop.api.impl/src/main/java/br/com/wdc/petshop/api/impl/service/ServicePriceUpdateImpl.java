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

/**
 * Saves the services' table: each service's four prices and, when given, its minutes, every line checked before any is
 * written.
 */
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
        var table = action.table() == null || action.table()
                .services() == null ? List.<ServiceStructs.ServicePrices>of()
                        : action.table()
                                .services();
        var changes = changesOf(table);
        var services = this.repos.services();
        for (var change : changes) {
            services.update(change.after(), change.before(), change.projection());
        }
        // and as they are now, in one query, in the table's order
        var after = byId(services, changes.stream()
                .map(change -> change.before()
                        .id())
                .toList(), services.newProjection());
        return changes.stream()
                .map(change -> AuxServiceRows.rowOf(after.get(change.before()
                        .id())))
                .toList();
    }

    /** A line of the table: the service as it was, as it will be, and the fields its update compares. */
    private record Change(Service before, Service after, Service projection) {
    }

    /**
     * Each line of the table, checked in its order against the services as they were, read in one query; the minutes
     * written only for a line that gives them.
     */
    private List<Change> changesOf(List<ServiceStructs.ServicePrices> table) {
        var before = byId(this.repos.services(), table.stream()
                .filter(entry -> entry != null && entry.id() != null)
                .map(ServiceStructs.ServicePrices::id)
                .toList(), withMinutesProjection());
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
            changes.add(new Change(was, after, entry.minutes() == null ? pricesProjection() : withMinutesProjection()));
        }
        return changes;
    }

    /** A service's prices, by size. */
    private static Service pricesProjection() {
        return new Service()
                .withId(PV.i64)
                .withPrices(PV.singletonList(new ServicePrice()
                        .withSize(AnimalSize.M)
                        .withCents(PV.i32), null));
    }

    /** Its prices and its minutes. */
    private static Service withMinutesProjection() {
        return pricesProjection().withMinutes(PV.i32);
    }

    /** The services of {@code ids}, read with {@code projection}, by key. */
    private static Map<Long, Service> byId(ServiceRepository services, List<Long> ids, Service projection) {
        var found = new HashMap<Long, Service>();
        Blocks.ofKeys(ids.stream()
                .distinct()
                .toList(),
                block -> services.fetch(new ServiceCriteria()
                        .withServiceId(serviceId -> serviceId.in(block))
                        .withProjection(projection)))
                .forEach(service -> found.put(service.id(), service));
        return found;
    }
}
