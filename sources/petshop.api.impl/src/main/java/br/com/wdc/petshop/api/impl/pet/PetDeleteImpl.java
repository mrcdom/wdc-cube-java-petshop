package br.com.wdc.petshop.api.impl.pet;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.pet.PetDelete;
import br.com.wdc.petshop.api.pet.PetStructs;
import br.com.wdc.petshop.domain.visit.VisitCriteria;

/** Deletes a pet with no visit on record, with its vaccines and medical notes. */
public final class PetDeleteImpl implements ApiCall<PetDelete, Void> {

    private final ApiContext context;

    private final Repos repos;

    PetDeleteImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public Void run(PetDelete action) {
        this.context.requireRole(PetDelete.ROLES);
        var petId = new AuxPetLookup(this.repos).require(action.petId());
        if (this.repos.visits()
                .count(new VisitCriteria().withPetId(petId)) > 0) {
            throw new ApiException(PetStructs.Error.PET_IN_USE);
        }
        new AuxPetRemoval(this.repos).remove(petId);
        return null;
    }
}
