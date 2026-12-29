package br.com.wdc.petshop.api.impl.pet;

import static br.com.wdc.framework.domain.projection.ProjectionValues.PV;

import java.util.ArrayList;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.file.FileStructs;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.impl.file.AuxFileStorage;
import br.com.wdc.petshop.api.pet.PetPhotoCreate;
import br.com.wdc.petshop.api.pet.PetStructs.PetRow;
import br.com.wdc.petshop.domain.filerecord.FileRecord;
import br.com.wdc.petshop.domain.pet.Pet;
import br.com.wdc.petshop.domain.pet.PetPhoto;

/** Adds photos to a pet, after those it has; the first becomes the main one when there is none. */
public final class PetPhotoCreateImpl implements ApiImpl<PetPhotoCreate, PetRow> {

    @Override
    public PetRow run(PetPhotoCreate action, ApiContext context) {
        var repos = Repos.of(context);
        context.requireRole(PetPhotoCreate.ROLES);
        var pets = repos.pets();
        var petId = new AuxPetLookup(repos).require(action.petId());
        var projection = new Pet()
                .withId(PV.i64)
                .withPhotos(PV.singletonList(new PetPhoto().withFile(new FileRecord().withId(PV.i64)), null))
                .withMainPhoto(new FileRecord().withId(PV.i64));
        var current = pets.fetchById(petId, projection);
        var stored = AuxFileStorage.store(action.files(), FileStructs.IMAGE_TYPES, context);
        var photos = new ArrayList<PetPhoto>(current.photos() == null ? java.util.List.of() : current.photos());
        for (var file : stored) {
            photos.add(new PetPhoto().withFile(new FileRecord().withId(file.id())));
        }
        var main = current.mainPhoto() != null ? current.mainPhoto()
                : new FileRecord().withId(stored.get(0)
                        .id());
        pets.update(new Pet()
                .withId(petId)
                .withPhotos(java.util.List.copyOf(photos))
                .withMainPhoto(main), current, projection);
        return new AuxPetLookup(repos).row(petId);
    }
}
