package br.com.wdc.petshop.api.impl.pet;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.file.FileStructs.FileSummary;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.pet.PetStructs.PetRow;
import br.com.wdc.petshop.api.pet.PetUpdate;
import br.com.wdc.petshop.domain.pet.Pet;
import br.com.wdc.petshop.domain.pet.PetRepository;

/** Changes a pet's registration: every field; its photos only removed or reordered. */
public final class PetUpdateImpl implements ApiImpl<PetUpdate, PetRow> {

    @Override
    public PetRow run(PetUpdate action, ApiContext context) {
        context.requireRole(PetUpdate.ROLES);
        var pets = PetRepository.BEAN.get()
                .with(PetshopAmbients.of(context));
        var projection = AuxPetRows.projection();
        var current = pets.fetchById(new AuxPetLookup(PetshopAmbients.of(context)).require(action.petId()), projection);
        var photos = AuxPetRows.rowOf(current)
                .photos()
                .stream()
                .map(FileSummary::id)
                .toList();
        var changed = new AuxPetFieldsReader(context).read(action.fields(), new Pet().withId(current.id()), photos);
        pets.update(changed, current, projection);
        return new AuxPetLookup(PetshopAmbients.of(context)).row(current.id());
    }
}
