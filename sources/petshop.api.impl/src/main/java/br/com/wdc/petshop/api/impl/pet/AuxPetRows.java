package br.com.wdc.petshop.api.impl.pet;

import static br.com.wdc.framework.domain.projection.ProjectionValues.PV;

import java.time.LocalDate;
import java.util.List;
import java.util.function.Function;

import br.com.wdc.petshop.api.impl.Codes;
import br.com.wdc.petshop.api.impl.file.AuxFileStorage;
import br.com.wdc.petshop.api.pet.PetStructs;
import br.com.wdc.petshop.api.pet.PetStructs.PetRow;
import br.com.wdc.petshop.api.pet.PetStructs.Weighing;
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
        return new Pet()
                .withId(PV.i64)
                .withCustomer(new Customer()
                        .withId(PV.i64)
                        .withName(PV.str))
                .withName(PV.str)
                .withSpecies(new Species()
                        .withId(PV.str)
                        .withName(PV.str))
                .withBreed(new Breed()
                        .withId(PV.i64)
                        .withName(PV.str))
                .withSize(AnimalSize.M)
                .withSex(PetSex.M)
                .withCoat(PV.str)
                .withBirth(LocalDate.MIN)
                .withNeutered(PV.bool)
                .withAllergies(PV.str)
                .withWeights(PV.singletonList(new PetWeight()
                        .withDate(LocalDate.MIN)
                        .withGrams(PV.i32), null))
                .withPhotos(PV.singletonList(new PetPhoto().withFile(new FileRecord()
                        .withId(PV.i64)
                        .withName(PV.str)
                        .withType(PV.str)
                        .withSize(PV.i32)), null))
                .withMainPhoto(new FileRecord().withId(PV.i64))
                .withFather(new Pet()
                        .withId(PV.i64)
                        .withName(PV.str))
                .withMother(new Pet()
                        .withId(PV.i64)
                        .withName(PV.str));
    }

    static PetRow rowOf(Pet pet) {
        var weights = pet.weights() == null ? List.<PetWeight>of() : pet.weights();
        var photos = pet.photos() == null ? List.<PetPhoto>of() : pet.photos();
        return new PetRow(pet.id(), fieldOf(pet.customer(), Customer::id), text(fieldOf(pet.customer(),
                Customer::name)), text(pet.name()), fieldOf(pet.species(), Species::id), text(
                        fieldOf(pet.species(),
                                Species::name)),
                fieldOf(pet.breed(), Breed::id), text(fieldOf(pet.breed(), Breed::name)),
                pet.size() == null ? PetStructs.AnimalSize.M : Codes.as(PetStructs.AnimalSize.class, pet.size()),
                pet.sex() == null ? PetStructs.Sex.M : Codes.as(PetStructs.Sex.class, pet.sex()),
                text(pet.coat()), fieldOf(pet.birth(), LocalDate::toString), Boolean.TRUE.equals(pet.neutered()),
                text(pet.allergies()), weights.stream()
                        .map(weight -> new Weighing(weight.date()
                                .toString(), weight.grams()))
                        .toList(),
                photos.stream()
                        .filter(photo -> photo.file() != null)
                        .map(photo -> AuxFileStorage.summaryOf(photo.file()))
                        .toList(),
                fieldOf(pet.mainPhoto(), FileRecord::id), fieldOf(pet.father(), Pet::id), text(fieldOf(pet.father(),
                        Pet::name)),
                fieldOf(pet.mother(), Pet::id), text(fieldOf(pet.mother(), Pet::name)));
    }

    /** A field of {@code bean}; {@code null} when there is no bean. */
    private static <T, V> V fieldOf(T bean, Function<T, V> field) {
        return bean == null ? null : field.apply(bean);
    }

    private static String text(String value) {
        return value == null ? "" : value;
    }
}
