package br.com.wdc.petshop.api.impl.pet;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.pet.PetDelete;
import br.com.wdc.petshop.api.pet.PetStructs;
import br.com.wdc.petshop.domain.visit.VisitCriteria;

/** Deletes a pet with no visit on record, with its vaccines and medical notes. */
public final class PetDeleteImpl implements ApiImpl<PetDelete, Void> {

    @Override
    public Void run(PetDelete action, ApiContext context) {
        context.requireRole(PetDelete.ROLES);
        var repos = Repos.of(context);
        var petId = new AuxPetLookup(repos).require(action.petId());
        if (repos.visits()
                .count(new VisitCriteria().withPetId(petId)) > 0) {
            throw new ApiException(PetStructs.Error.PET_IN_USE);
        }
        new AuxPetRemoval(repos).remove(petId);
        return null;
    }
}
