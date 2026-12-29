package br.com.wdc.petshop.api.impl.service;

import java.util.ArrayList;
import java.util.List;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.petshop.api.impl.Codes;
import br.com.wdc.petshop.api.service.ServiceStructs;
import br.com.wdc.petshop.api.service.ServiceStructs.ServiceFields;
import br.com.wdc.petshop.api.service.ServiceStructs.SizePrice;
import br.com.wdc.petshop.domain.AnimalSize;
import br.com.wdc.petshop.domain.service.Service;
import br.com.wdc.petshop.domain.service.ServiceCategory;
import br.com.wdc.petshop.domain.service.ServicePrice;

/** What a service's save writes, read from what was sent: every field checked, its prices for each size. */
final class AuxServiceFieldsReader {

    private AuxServiceFieldsReader() {
    }

    /** The largest price, in cents. */
    static final int MAX_PRICE = 10_000_000;

    /** What a registration writes into a service, as the TypeScript pet shop reads it. */
    static Service read(ServiceFields fields, Service into) {
        if (fields == null) {
            throw new ApiException(ServiceStructs.Error.INVALID_NAME);
        }
        var category = Codes.as(ServiceCategory.class, fields.category());
        if (category == null) {
            throw new ApiException(ServiceStructs.Error.INVALID_CATEGORY);
        }
        var name = fields.name() == null ? ""
                : fields.name()
                        .strip();
        if (name.isEmpty() || name.length() > 60) {
            throw new ApiException(ServiceStructs.Error.INVALID_NAME);
        }
        var minutes = minutesOf(fields.minutes());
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

    /** A service's minutes: 5 to 720. */
    static int minutesOf(Integer minutes) {
        if (minutes == null || minutes < 5 || minutes > 720) {
            throw new ApiException(ServiceStructs.Error.INVALID_MINUTES);
        }
        return minutes;
    }

    /** A price for each of the four sizes, 0 to {@value #MAX_PRICE} cents. */
    static List<ServicePrice> pricesOf(List<SizePrice> prices) {
        var out = new ArrayList<ServicePrice>();
        for (var size : AnimalSize.values()) {
            var price = prices == null ? null
                    : prices.stream()
                            .filter(each -> each != null && Codes.as(AnimalSize.class, each.size()) == size)
                            .findFirst()
                            .orElse(null);
            if (price == null || price.cents() == null || price.cents() < 0 || price.cents() > MAX_PRICE) {
                throw new ApiException(ServiceStructs.Error.INVALID_PRICES);
            }
            out.add(new ServicePrice()
                    .withSize(size)
                    .withCents(price.cents()));
        }
        return List.copyOf(out);
    }
}
