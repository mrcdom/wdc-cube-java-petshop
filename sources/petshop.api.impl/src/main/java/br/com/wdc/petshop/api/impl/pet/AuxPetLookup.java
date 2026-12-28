package br.com.wdc.petshop.api.impl.pet;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.petshop.api.pet.PetStructs;
import br.com.wdc.petshop.api.pet.PetStructs.PetRow;
import br.com.wdc.petshop.domain.PetshopAmbient;
import br.com.wdc.petshop.domain.pet.PetCriteria;
import br.com.wdc.petshop.domain.pet.PetRepository;

/** Finds a pet, in the request's ambient; {@code PET_NOT_FOUND} when there is none. */
final class AuxPetLookup {

    private final PetRepository pets;

    AuxPetLookup(PetshopAmbient ambient) {
        this.pets = PetRepository.BEAN.get()
                .with(ambient);
    }

    /** The pet's key, when there is such a pet; {@code PET_NOT_FOUND} otherwise. */
    long require(Long petId) {
        if (petId == null || this.pets.count(new PetCriteria().withPetId(petId)) == 0) {
            throw new ApiException(PetStructs.Error.PET_NOT_FOUND);
        }
        return petId;
    }

    /** The pet's row; {@code PET_NOT_FOUND} when there is no such pet. */
    PetRow row(Long petId) {
        var pet = petId == null ? null : this.pets.fetchById(petId, AuxPetRows.projection());
        if (pet == null) {
            throw new ApiException(PetStructs.Error.PET_NOT_FOUND);
        }
        return AuxPetRows.rowOf(pet);
    }
}
