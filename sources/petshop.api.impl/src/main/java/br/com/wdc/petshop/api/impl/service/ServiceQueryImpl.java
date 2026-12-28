package br.com.wdc.petshop.api.impl.service;

import java.text.Collator;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.service.ServiceQuery;
import br.com.wdc.petshop.api.service.ServiceQuery.ServiceRow;
import br.com.wdc.petshop.api.service.ServiceQuery.SizePrice;
import br.com.wdc.petshop.domain.service.Service;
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
        var collator = Collator.getInstance(Locale.forLanguageTag(context.language()));
        collator.setStrength(Collator.PRIMARY);
        return services.fetch(new ServiceCriteria().withProjection(services.newProjection()), 0, MOST)
                .stream()
                .sorted(Comparator.comparing((Service service) -> service.category()
                        .ordinal())
                        .thenComparing(service -> service.name() == null ? "" : service.name(), collator)
                        .thenComparing(Service::id))
                .map(ServiceQueryImpl::rowOf)
                .toList();
    }

    static ServiceRow rowOf(Service service) {
        var prices = service.prices() == null ? List.<SizePrice>of()
                : service.prices()
                        .stream()
                        .sorted(Comparator.comparing(price -> price.size()
                                .ordinal()))
                        .map(price -> new SizePrice(price.size()
                                .name(), price.cents()))
                        .toList();
        return new ServiceRow(service.id(), service.category()
                .name(), service.name() == null ? "" : service.name(), service.minutes(), prices, service.color());
    }
}
