package br.com.wdc.petshop.api.impl.pet;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.pet.PetDelete;
import br.com.wdc.petshop.api.pet.PetStructs;
import br.com.wdc.petshop.domain.pet.PetRepository;
import br.com.wdc.petshop.domain.visit.VisitCriteria;
import br.com.wdc.petshop.domain.visit.VisitRepository;

/** Deletes a pet with no visit on record, with its vaccines and medical notes. */
public final class PetDeleteImpl implements ApiImpl<PetDelete, Void> {

    @Override
    public Void run(PetDelete action, ApiContext context) {
        context.requireRole(PetDelete.ROLES);
        var ambient = PetshopAmbients.of(context);
        var pets = PetRepository.BEAN.get()
                .with(ambient);
        var petId = PetRows.require(pets, action.petId());
        if (VisitRepository.BEAN.get()
                .with(ambient)
                .count(new VisitCriteria().withPetId(petId)) > 0) {
            throw new ApiException(PetStructs.Error.PET_IN_USE);
        }
        PetRemoval.remove(pets, petId);
        return null;
    }
}
