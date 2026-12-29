package br.com.wdc.petshop.api.impl.pet;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.petshop.api.file.FileStructs.FileSummary;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.pet.PetStructs.PetRow;
import br.com.wdc.petshop.api.pet.PetUpdate;
import br.com.wdc.petshop.domain.pet.Pet;

/** Changes a pet's registration: every field; its photos only removed or reordered. */
public final class PetUpdateImpl implements ApiCall<PetUpdate, PetRow> {

    private final ApiContext context;

    private final Repos repos;

    PetUpdateImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public PetRow run(PetUpdate action) {
        this.context.requireRole(PetUpdate.ROLES);
        var pets = this.repos.pets();
        var projection = AuxPetRows.projection();
        var current = pets.fetchById(new AuxPetLookup(this.repos).require(action.petId()), projection);
        var photos = AuxPetRows.rowOf(current)
                .photos()
                .stream()
                .map(FileSummary::id)
                .toList();
        var changed = new AuxPetFieldsReader(this.context).read(action.fields(), new Pet().withId(current.id()),
                photos);
        pets.update(changed, current, projection);
        return new AuxPetLookup(this.repos).row(current.id());
    }
}
