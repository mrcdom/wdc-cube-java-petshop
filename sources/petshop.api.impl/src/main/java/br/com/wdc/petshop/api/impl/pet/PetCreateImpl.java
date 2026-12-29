package br.com.wdc.petshop.api.impl.pet;

import java.util.List;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.pet.PetCreate;
import br.com.wdc.petshop.api.pet.PetStructs.PetRow;
import br.com.wdc.petshop.domain.pet.Pet;

/** Registers a pet, with no photos (they come apart, {@code PetPhotoCreate}). */
public final class PetCreateImpl implements ApiImpl<PetCreate, PetRow> {

    @Override
    public PetRow run(PetCreate action, ApiContext context) {
        var repos = Repos.of(context);
        context.requireRole(PetCreate.ROLES);
        var pets = repos.pets();
        var pet = new AuxPetFieldsReader(context).read(action.fields(), new Pet(), List.of());
        pets.insert(pet);
        return new AuxPetLookup(repos).row(pet.id());
    }
}
