package br.com.wdc.petshop.api.impl.pet;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.framework.domain.projection.ProjectionValues;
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
public final class PetImageGetImpl implements ApiImpl<PetImageGet, byte[]> {

    @Override
    public byte[] run(PetImageGet action, ApiContext context) {
        var repos = Repos.of(context);
        context.requireUser();
        var pv = ProjectionValues.INSTANCE;
        var pet = action.petId() == null ? null
                : repos.pets()
                        .fetchById(action.petId(), new Pet().withId(pv.i64)
                                .withName(pv.str)
                                .withSpecies(new Species().withId(pv.str))
                                .withCoat(pv.str)
                                .withBreed(new Breed().withId(pv.i64)
                                        .withGroup(pv.str)));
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
}
