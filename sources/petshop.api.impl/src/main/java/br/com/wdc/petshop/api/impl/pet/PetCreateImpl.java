package br.com.wdc.petshop.api.impl.pet;

import java.util.List;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.pet.PetCreate;
import br.com.wdc.petshop.api.pet.PetStructs.PetRow;
import br.com.wdc.petshop.domain.pet.Pet;
import br.com.wdc.petshop.domain.pet.PetRepository;

/** Registers a pet, with no photos (they come apart, {@code PetPhotoCreate}). */
public final class PetCreateImpl implements ApiImpl<PetCreate, PetRow> {

    @Override
    public PetRow run(PetCreate action, ApiContext context) {
        context.requireRole(PetCreate.ROLES);
        var pets = PetRepository.BEAN.get()
                .with(PetshopAmbients.of(context));
        var pet = new AuxPetFieldsReader(context).read(action.fields(), new Pet(), List.of());
        pets.insert(pet);
        return new AuxPetLookup(PetshopAmbients.of(context)).row(pet.id());
    }
}
