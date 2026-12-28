package br.com.wdc.petshop.api.impl.pet;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.impl.Pages;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.pet.PetQuery;
import br.com.wdc.petshop.api.pet.PetQuery.PetPage;
import br.com.wdc.petshop.domain.pet.PetRepository;

/** A page of pets, for any member of the staff: every unit's pets are the chain's. */
public final class PetQueryImpl implements ApiImpl<PetQuery, PetPage> {

    @Override
    public PetPage run(PetQuery action, ApiContext context) {
        context.requireUser();
        var pets = PetRepository.BEAN.get()
                .with(PetshopAmbients.of(context));
        var criteria = AuxPetFilters
                .filters(action.search(), action.speciesId(), AuxPetFilters.sizeOf(action.animalSize()), action
                        .customerId())
                .withOrderBy(AuxPetFilters.orderOf(action.sort()));
        var total = pets.count(criteria);
        var pages = Pages.of(action.page(), action.size(), PetQuery.DEFAULT_SIZE, total);
        var rows = pets.fetch(criteria.withProjection(AuxPetRows.projection()), pages.offset(), pages.size())
                .stream()
                .map(AuxPetRows::rowOf)
                .toList();
        return new PetPage(rows, pages.page(), pages.totalPages(), total);
    }
}
