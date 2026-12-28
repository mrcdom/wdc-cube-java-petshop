package br.com.wdc.petshop.api.impl.service;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.petshop.api.service.ServiceStructs;
import br.com.wdc.petshop.api.service.ServiceStructs.ServiceFields;
import br.com.wdc.petshop.api.service.ServiceStructs.ServiceRow;
import br.com.wdc.petshop.api.service.ServiceStructs.SizePrice;
import br.com.wdc.petshop.domain.AnimalSize;
import br.com.wdc.petshop.domain.service.Service;
import br.com.wdc.petshop.domain.service.ServiceCategory;
import br.com.wdc.petshop.domain.service.ServicePrice;
import br.com.wdc.petshop.domain.service.ServiceRepository;

/** A service as the actions of the subject {@code service} answer it, and what a registration writes. */
final class ServiceRows {

    /** The largest price, in cents. */
    static final int MAX_PRICE = 10_000_000;

    private ServiceRows() {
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

    /** By category, then by name in the request's language. */
    static Comparator<Service> order(ApiContext context) {
        var collator = Collator.getInstance(Locale.forLanguageTag(context.language()));
        collator.setStrength(Collator.PRIMARY);
        return Comparator.comparing((Service service) -> service.category()
                .ordinal())
                .thenComparing(service -> service.name() == null ? "" : service.name(), collator)
                .thenComparing(Service::id);
    }

    /** The service's row; {@code SERVICE_NOT_FOUND} when there is no such service. */
    static Service find(ServiceRepository services, Long serviceId) {
        var service = serviceId == null ? null : services.fetchById(serviceId, services.newProjection());
        if (service == null) {
            throw new ApiException(ServiceStructs.Error.SERVICE_NOT_FOUND);
        }
        return service;
    }

    /** What a registration writes into a service, as the TypeScript pet shop reads it. */
    static Service read(ServiceFields fields, Service into) {
        if (fields == null) {
            throw new ApiException(ServiceStructs.Error.INVALID_NAME);
        }
        ServiceCategory category;
        try {
            category = ServiceCategory.valueOf(fields.category());
        } catch (IllegalArgumentException | NullPointerException wrong) {
            throw new ApiException(ServiceStructs.Error.INVALID_CATEGORY);
        }
        var name = fields.name() == null ? "" : fields.name()
                .strip();
        if (name.isEmpty() || name.length() > 60) {
            throw new ApiException(ServiceStructs.Error.INVALID_NAME);
        }
        var minutes = fields.minutes();
        if (minutes == null || minutes < 5 || minutes > 720) {
            throw new ApiException(ServiceStructs.Error.INVALID_MINUTES);
        }
        var color = fields.color() == null || fields.color()
                .isEmpty() ? category.color() : fields.color();
        if (!color.matches("#[0-9a-fA-F]{6}")) {
            throw new ApiException(ServiceStructs.Error.INVALID_COLOR);
        }
        return into.withCategory(category)
                .withName(name)
                .withMinutes(minutes)
                .withPrices(pricesOf(fields.prices()))
                .withColor(color);
    }

    /** A price for each of the four sizes, 0 to {@value #MAX_PRICE} cents. */
    static List<ServicePrice> pricesOf(List<SizePrice> prices) {
        var out = new ArrayList<ServicePrice>();
        for (var size : AnimalSize.values()) {
            var price = prices == null ? null
                    : prices.stream()
                            .filter(each -> each != null && size.name()
                                    .equals(each.size()))
                            .findFirst()
                            .orElse(null);
            if (price == null || price.cents() == null || price.cents() < 0 || price.cents() > MAX_PRICE) {
                throw new ApiException(ServiceStructs.Error.INVALID_PRICES);
            }
            out.add(new ServicePrice().withSize(size)
                    .withCents(price.cents()));
        }
        return List.copyOf(out);
    }
}
