package br.com.wdc.petshop.api.impl.pet;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.pet.PetGet;
import br.com.wdc.petshop.api.pet.PetStructs.PetRow;

/** A pet's row, for any member of the staff. */
public final class PetGetImpl implements ApiCall<PetGet, PetRow> {

    private final ApiContext context;

    private final Repos repos;

    PetGetImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public PetRow run(PetGet action) {
        this.context.requireUser();
        return new AuxPetLookup(this.repos).row(action.petId());
    }
}
