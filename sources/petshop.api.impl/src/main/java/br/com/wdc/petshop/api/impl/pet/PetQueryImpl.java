package br.com.wdc.petshop.api.impl.pet;

import java.util.Objects;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.pet.PetQuery;
import br.com.wdc.petshop.api.pet.PetQuery.PetPage;

/** A page of pets, for any member of the staff: every unit's pets are the chain's. */
public final class PetQueryImpl implements ApiCall<PetQuery, PetPage> {

    private final ApiContext context;

    private final Repos repos;

    PetQueryImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public PetPage run(PetQuery action) {
        this.context.requireUser();
        var pets = this.repos.pets();
        var criteria = AuxPetFilters
                .filters(action.search(), action.speciesId(), AuxPetFilters.sizeOf(action.animalSize()), action
                        .customerId())
                .withOrderBy(AuxPetFilters.orderOf(action.sort()));
        // past the last page, the last
        var asked = Objects.requireNonNullElse(action.page(), 0);
        var size = Objects.requireNonNullElse(action.size(), PetQuery.DEFAULT_SIZE);
        var page = pets.fetchPage(criteria.withProjection(AuxPetRows.projection()), asked, size);
        var rows = page.items()
                .stream()
                .map(AuxPetRows::rowOf)
                .toList();
        return new PetPage(rows, page.page(), page.totalPages(), page.totalItems());
    }
}
