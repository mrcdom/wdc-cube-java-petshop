package br.com.wdc.petshop.api.impl.pet;

import java.time.LocalDate;
import java.util.List;

import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.impl.Codes;
import br.com.wdc.petshop.api.impl.file.AuxFileStorage;
import br.com.wdc.petshop.api.pet.PetStructs.PetRow;
import br.com.wdc.petshop.api.pet.PetStructs.Weighing;
import br.com.wdc.petshop.api.pet.PetStructs;
import br.com.wdc.petshop.domain.AnimalSize;
import br.com.wdc.petshop.domain.breed.Breed;
import br.com.wdc.petshop.domain.customer.Customer;
import br.com.wdc.petshop.domain.filerecord.FileRecord;
import br.com.wdc.petshop.domain.pet.Pet;
import br.com.wdc.petshop.domain.pet.PetPhoto;
import br.com.wdc.petshop.domain.pet.PetSex;
import br.com.wdc.petshop.domain.pet.PetWeight;
import br.com.wdc.petshop.domain.species.Species;

/** The pet's row, as the actions of the subject {@code pet} answer it, and the list's filters and order. */
final class AuxPetRows {

    private AuxPetRows() {
    }

    /** What a row reads: the record, its customer's, species', breed's and parents' names, weighings and photos. */
    static Pet projection() {
        var pv = ProjectionValues.INSTANCE;
        return new Pet().withId(pv.i64)
                .withCustomer(new Customer().withId(pv.i64)
                        .withName(pv.str))
                .withName(pv.str)
                .withSpecies(new Species().withId(pv.str)
                        .withName(pv.str))
                .withBreed(new Breed().withId(pv.i64)
                        .withName(pv.str))
                .withSize(AnimalSize.M)
                .withSex(PetSex.M)
                .withCoat(pv.str)
                .withBirth(LocalDate.MIN)
                .withNeutered(pv.bool)
                .withAllergies(pv.str)
                .withWeights(pv.singletonList(new PetWeight().withDate(LocalDate.MIN)
                        .withGrams(pv.i32), null))
                .withPhotos(pv.singletonList(new PetPhoto().withFile(new FileRecord().withId(pv.i64)
                        .withName(pv.str)
                        .withType(pv.str)
                        .withSize(pv.i32)), null))
                .withMainPhoto(new FileRecord().withId(pv.i64))
                .withFather(new Pet().withId(pv.i64)
                        .withName(pv.str))
                .withMother(new Pet().withId(pv.i64)
                        .withName(pv.str));
    }

    static PetRow rowOf(Pet pet) {
        var weights = pet.weights() == null ? List.<PetWeight>of() : pet.weights();
        var photos = pet.photos() == null ? List.<PetPhoto>of() : pet.photos();
        return new PetRow(pet.id(), pet.customer() == null ? null
                : pet.customer()
                        .id(),
                pet.customer() == null ? ""
                        : text(pet.customer()
                                .name()),
                text(pet.name()), pet.species() == null ? null
                        : pet.species()
                                .id(),
                pet.species() == null ? ""
                        : text(pet.species()
                                .name()),
                pet.breed() == null ? null
                        : pet.breed()
                                .id(),
                pet.breed() == null ? ""
                        : text(pet.breed()
                                .name()),
                pet.size() == null ? PetStructs.AnimalSize.M : Codes.as(PetStructs.AnimalSize.class, pet.size()),
                pet.sex() == null ? PetStructs.Sex.M : Codes.as(PetStructs.Sex.class, pet.sex()),
                text(pet.coat()), pet.birth() == null ? null
                        : pet.birth()
                                .toString(),
                Boolean.TRUE.equals(pet.neutered()), text(pet.allergies()), weights.stream()
                        .map(weight -> new Weighing(weight.date()
                                .toString(), weight.grams()))
                        .toList(),
                photos.stream()
                        .filter(photo -> photo.file() != null)
                        .map(photo -> AuxFileStorage.summaryOf(photo.file()))
                        .toList(),
                pet.mainPhoto() == null ? null
                        : pet.mainPhoto()
                                .id(),
                pet.father() == null ? null
                        : pet.father()
                                .id(),
                pet.father() == null ? ""
                        : text(pet.father()
                                .name()),
                pet.mother() == null ? null
                        : pet.mother()
                                .id(),
                pet.mother() == null ? ""
                        : text(pet.mother()
                                .name()));
    }

    private static String text(String value) {
        return value == null ? "" : value;
    }
}
