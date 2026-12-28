package br.com.wdc.petshop.api.impl.service;

import java.util.Comparator;
import java.util.List;

import br.com.wdc.petshop.api.impl.Codes;
import br.com.wdc.petshop.api.pet.PetStructs;
import br.com.wdc.petshop.api.service.ServiceStructs.ServiceRow;
import br.com.wdc.petshop.api.service.ServiceStructs.SizePrice;
import br.com.wdc.petshop.api.service.ServiceStructs;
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
                        .map(price -> new SizePrice(Codes.as(PetStructs.AnimalSize.class, price.size()), price
                                .cents()))
                        .toList();
        return new ServiceRow(service.id(), Codes.as(ServiceStructs.ServiceCategory.class, service.category()),
                service.name() == null ? "" : service.name(), service.minutes(), prices, service.color());
    }

}
