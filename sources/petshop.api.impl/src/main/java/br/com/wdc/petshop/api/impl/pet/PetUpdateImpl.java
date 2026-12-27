package br.com.wdc.petshop.api.impl.pet;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.pet.PetUpdate;
import br.com.wdc.petshop.api.pet.PetStructs.PetRow;
import br.com.wdc.petshop.domain.pet.Pet;
import br.com.wdc.petshop.domain.pet.PetRepository;

/** Changes a pet's registration: every field; its photos only removed or reordered. */
public final class PetUpdateImpl implements ApiImpl<PetUpdate, PetRow> {

    @Override
    public PetRow run(PetUpdate action, ApiContext context) {
        context.requireRole(PetUpdate.ROLES);
        var pets = PetRepository.BEAN.get()
                .with(PetshopAmbients.of(context));
        var projection = PetRows.projection();
        var current = pets.fetchById(PetRows.require(pets, action.petId()), projection);
        var photos = PetRows.rowOf(current)
                .photos()
                .stream()
                .map(photo -> photo.id())
                .toList();
        var changed = PetFieldsReader.read(action.fields(), new Pet().withId(current.id()), photos, context, pets);
        pets.update(changed, current, projection);
        return PetRows.find(pets, current.id());
    }
}
