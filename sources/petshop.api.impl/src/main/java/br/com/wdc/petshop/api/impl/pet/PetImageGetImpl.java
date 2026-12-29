package br.com.wdc.petshop.api.impl.pet;

import static br.com.wdc.framework.domain.projection.ProjectionValues.PV;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.pet.PetImageGet;
import br.com.wdc.petshop.api.pet.PetStructs;
import br.com.wdc.petshop.domain.breed.Breed;
import br.com.wdc.petshop.domain.pet.Pet;
import br.com.wdc.petshop.domain.species.Species;

/**
 * A pet's drawn portrait, for any member of the staff: drawn from the coat and the breed group in their default
 * (English) texts, whatever the request's language.
 */
public final class PetImageGetImpl implements ApiCall<PetImageGet, byte[]> {

    private final ApiContext context;

    private final Repos repos;

    PetImageGetImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public byte[] run(PetImageGet action) {
        this.context.requireUser();
        var pet = action.petId() == null ? null
                : this.repos.pets()
                        .fetchById(action.petId(), portraitProjection());
        if (pet == null) {
            throw new ApiException(PetStructs.Error.PET_NOT_FOUND);
        }
        return AuxPetPortraits.svg(pet.id(), pet.name(), pet.species() == null ? null
                : pet.species()
                        .id(),
                pet.coat(), pet.breed() == null ? null
                        : pet.breed()
                                .group(),
                action.variant() == null ? 0 : action.variant());
    }

    /** What the pet's portrait is drawn from: its name, species and coat, and its breed's group. */
    private static Pet portraitProjection() {
        return new Pet()
                .withId(PV.i64)
                .withName(PV.str)
                .withSpecies(new Species().withId(PV.str))
                .withCoat(PV.str)
                .withBreed(new Breed()
                        .withId(PV.i64)
                        .withGroup(PV.str));
    }
}
