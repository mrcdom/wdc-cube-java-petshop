package br.com.wdc.petshop.api.impl.pet;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.file.FileStructs.FileSummary;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.pet.PetStructs.PetRow;
import br.com.wdc.petshop.api.pet.PetUpdate;
import br.com.wdc.petshop.domain.pet.Pet;

/** Changes a pet's registration: every field; its photos only removed or reordered. */
public final class PetUpdateImpl implements ApiImpl<PetUpdate, PetRow> {

    @Override
    public PetRow run(PetUpdate action, ApiContext context) {
        var repos = Repos.of(context);
        context.requireRole(PetUpdate.ROLES);
        var pets = repos.pets();
        var projection = AuxPetRows.projection();
        var current = pets.fetchById(new AuxPetLookup(repos).require(action.petId()), projection);
        var photos = AuxPetRows.rowOf(current)
                .photos()
                .stream()
                .map(FileSummary::id)
                .toList();
        var changed = new AuxPetFieldsReader(context).read(action.fields(), new Pet().withId(current.id()), photos);
        pets.update(changed, current, projection);
        return new AuxPetLookup(repos).row(current.id());
    }
}
