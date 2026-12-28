package br.com.wdc.petshop.api.impl.service;

import java.util.Comparator;
import java.util.List;

import br.com.wdc.petshop.api.service.ServiceStructs.ServiceRow;
import br.com.wdc.petshop.api.service.ServiceStructs.SizePrice;
import br.com.wdc.petshop.domain.service.Service;

/** A service mapped: its row, with its prices for each size. */
final class AuxServiceRows {

    private AuxServiceRows() {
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
