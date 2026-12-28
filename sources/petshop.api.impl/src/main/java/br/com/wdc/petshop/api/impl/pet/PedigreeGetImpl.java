package br.com.wdc.petshop.api.impl.pet;

import java.text.Collator;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.Locale;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.impl.Codes;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.pet.PedigreeGet.Pedigree;
import br.com.wdc.petshop.api.pet.PedigreeGet.PedigreeChild;
import br.com.wdc.petshop.api.pet.PedigreeGet.PedigreeNode;
import br.com.wdc.petshop.api.pet.PedigreeGet;
import br.com.wdc.petshop.api.pet.PetStructs;
import br.com.wdc.petshop.domain.breed.Breed;
import br.com.wdc.petshop.domain.filerecord.FileRecord;
import br.com.wdc.petshop.domain.pet.Pet;
import br.com.wdc.petshop.domain.pet.PetCriteria;
import br.com.wdc.petshop.domain.pet.PetRepository;
import br.com.wdc.petshop.domain.pet.PetSex;

/**
 * A pet's pedigree: the pet and three generations of ancestors in one read (a projection nested through the father
 * and the mother), and its offspring, by name in the request's language.
 */
public final class PedigreeGetImpl implements ApiImpl<PedigreeGet, Pedigree> {

    /** The generations above the pet. */
    static final int GENERATIONS = 3;

    @Override
    public Pedigree run(PedigreeGet action, ApiContext context) {
        context.requireUser();
        var pets = PetRepository.BEAN.get()
                .with(PetshopAmbients.of(context));
        var petId = new AuxPetLookup(PetshopAmbients.of(context)).require(action.petId());
        var pet = pets.fetchById(petId, ancestry(GENERATIONS));
        var collator = Collator.getInstance(Locale.forLanguageTag(context.language()));
        collator.setStrength(Collator.PRIMARY);
        var pv = ProjectionValues.INSTANCE;
        var children = pets.fetch(new PetCriteria().withAnyOf(new PetCriteria().withFatherId(petId),
                new PetCriteria().withMotherId(petId))
                .withProjection(new Pet().withId(pv.i64)
                        .withName(pv.str)
                        .withSex(PetSex.M)
                        .withBirth(LocalDate.MIN)
                        .withMainPhoto(new FileRecord().withId(pv.i64))),
                0, 500)
                .stream()
                .sorted(Comparator.comparing((Pet child) -> child.name() == null ? "" : child.name(), collator)
                        .thenComparing(Pet::id))
                .map(child -> new PedigreeChild(child.id(), child.name(), sexOf(child), dayOf(child.birth()),
                        photoOf(child)))
                .toList();
        return new Pedigree(nodeOf(pet, GENERATIONS), children);
    }

    /** The projection of a pet and {@code depth} generations above it. */
    private static Pet ancestry(int depth) {
        var pv = ProjectionValues.INSTANCE;
        var node = new Pet().withId(pv.i64)
                .withName(pv.str)
                .withSex(PetSex.M)
                .withBreed(new Breed().withId(pv.i64)
                        .withName(pv.str))
                .withBirth(LocalDate.MIN)
                .withMainPhoto(new FileRecord().withId(pv.i64));
        return depth > 0 ? node.withFather(ancestry(depth - 1))
                .withMother(ancestry(depth - 1)) : node;
    }

    private static PedigreeNode nodeOf(Pet pet, int depth) {
        if (pet == null || pet.id() == null) {
            return null;
        }
        return new PedigreeNode(pet.id(), pet.name() == null ? "" : pet.name(), sexOf(pet), pet.breed() == null
                || pet.breed()
                        .name() == null ? ""
                                : pet.breed()
                                        .name(),
                dayOf(pet.birth()), photoOf(pet), depth > 0 ? nodeOf(pet.father(), depth - 1) : null, depth > 0
                        ? nodeOf(pet.mother(), depth - 1)
                        : null);
    }

    private static PetStructs.Sex sexOf(Pet pet) {
        return pet.sex() == null ? PetStructs.Sex.M : Codes.as(PetStructs.Sex.class, pet.sex());
    }

    private static String dayOf(LocalDate day) {
        return day == null ? null : day.toString();
    }

    private static Long photoOf(Pet pet) {
        return pet.mainPhoto() == null ? null
                : pet.mainPhoto()
                        .id();
    }
}
