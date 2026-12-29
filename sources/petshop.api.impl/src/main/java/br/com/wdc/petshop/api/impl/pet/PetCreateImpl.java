package br.com.wdc.petshop.api.impl.pet;

import java.util.List;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.pet.PetCreate;
import br.com.wdc.petshop.api.pet.PetStructs.PetRow;
import br.com.wdc.petshop.domain.pet.Pet;

/** Registers a pet, with no photos (they come apart, {@code PetPhotoCreate}). */
public final class PetCreateImpl implements ApiCall<PetCreate, PetRow> {

    private final ApiContext context;

    private final Repos repos;

    PetCreateImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public PetRow run(PetCreate action) {
        this.context.requireRole(PetCreate.ROLES);
        var pets = this.repos.pets();
        var pet = new AuxPetFieldsReader(this.context).read(action.fields(), new Pet(), List.of());
        pets.insert(pet);
        return new AuxPetLookup(this.repos).row(pet.id());
    }
}
