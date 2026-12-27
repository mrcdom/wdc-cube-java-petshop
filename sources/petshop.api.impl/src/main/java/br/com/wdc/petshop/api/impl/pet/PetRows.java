package br.com.wdc.petshop.api.impl.pet;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.domain.exception.InvalidRequestException;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.impl.file.FileStorage;
import br.com.wdc.petshop.api.pet.PetQuery;
import br.com.wdc.petshop.api.pet.PetStructs;
import br.com.wdc.petshop.api.pet.PetStructs.PetRow;
import br.com.wdc.petshop.api.pet.PetStructs.Weighing;
import br.com.wdc.petshop.domain.AnimalSize;
import br.com.wdc.petshop.domain.SortTerm;
import br.com.wdc.petshop.domain.breed.Breed;
import br.com.wdc.petshop.domain.customer.Customer;
import br.com.wdc.petshop.domain.filerecord.FileRecord;
import br.com.wdc.petshop.domain.pet.Pet;
import br.com.wdc.petshop.domain.pet.PetCriteria;
import br.com.wdc.petshop.domain.pet.PetPhoto;
import br.com.wdc.petshop.domain.pet.PetRepository;
import br.com.wdc.petshop.domain.pet.PetSex;
import br.com.wdc.petshop.domain.pet.PetWeight;
import br.com.wdc.petshop.domain.species.Species;

/** The pet's row, as the actions of the subject {@code pet} answer it, and the list's filters and order. */
public final class PetRows {

    /** The most terms an order takes. */
    static final int MAX_SORT_TERMS = 4;

    private PetRows() {
    }

    /** What a row reads: the record, its customer's, species', breed's and parents' names, weighings and photos. */
    public static Pet projection() {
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

    public static PetRow rowOf(Pet pet) {
        var weights = pet.weights() == null ? List.<PetWeight>of() : pet.weights();
        var photos = pet.photos() == null ? List.<PetPhoto>of() : pet.photos();
        return new PetRow(pet.id(), pet.customer() == null ? null : pet.customer()
                .id(), pet.customer() == null ? "" : text(pet.customer()
                        .name()),
                text(pet.name()), pet.species() == null ? null : pet.species()
                        .id(),
                pet.species() == null ? "" : text(pet.species()
                        .name()),
                pet.breed() == null ? null : pet.breed()
                        .id(),
                pet.breed() == null ? "" : text(pet.breed()
                        .name()),
                pet.size() == null ? AnimalSize.M.name() : pet.size()
                        .name(),
                pet.sex() == null ? PetSex.M.name() : pet.sex()
                        .name(),
                text(pet.coat()), pet.birth() == null ? null : pet.birth()
                        .toString(),
                Boolean.TRUE.equals(pet.neutered()), text(pet.allergies()), weights.stream()
                        .map(weight -> new Weighing(weight.date()
                                .toString(), weight.grams()))
                        .toList(),
                photos.stream()
                        .filter(photo -> photo.file() != null)
                        .map(photo -> FileStorage.summaryOf(photo.file()))
                        .toList(),
                pet.mainPhoto() == null ? null : pet.mainPhoto()
                        .id(),
                pet.father() == null ? null : pet.father()
                        .id(),
                pet.father() == null ? "" : text(pet.father()
                        .name()),
                pet.mother() == null ? null : pet.mother()
                        .id(),
                pet.mother() == null ? "" : text(pet.mother()
                        .name()));
    }

    /** The pet's row; {@code PET_NOT_FOUND} when there is no such pet. */
    public static PetRow find(PetRepository pets, Long petId) {
        var pet = pets.fetchById(petId, projection());
        if (pet == null) {
            throw new ApiException(PetStructs.Error.PET_NOT_FOUND);
        }
        return rowOf(pet);
    }

    /** The pet's key, when there is such a pet; {@code PET_NOT_FOUND} otherwise. */
    public static long require(PetRepository pets, Long petId) {
        if (petId == null || pets.count(new PetCriteria().withPetId(petId)) == 0) {
            throw new ApiException(PetStructs.Error.PET_NOT_FOUND);
        }
        return petId;
    }

    /** A size of the request (S, M, L or XL); {@code null} for none; another, an invalid input. */
    static AnimalSize sizeOf(String size) {
        if (size == null || size.isEmpty()) {
            return null;
        }
        try {
            return AnimalSize.valueOf(size);
        } catch (IllegalArgumentException wrong) {
            throw new InvalidRequestException("animalSize: S, M, L or XL");
        }
    }

    static PetCriteria filters(String search, String speciesId, AnimalSize size, Long customerId) {
        return new PetCriteria().withSearch(search)
                .withSpeciesId(speciesId == null || speciesId.isEmpty() ? null : speciesId)
                .withSize(size)
                .withCustomerId(customerId);
    }

    /** The order of the request ({@code field:asc}, ...); by name when none. An unknown field is an invalid input. */
    static List<SortTerm<PetCriteria.Field>> orderOf(List<String> sort) {
        var terms = new ArrayList<SortTerm<PetCriteria.Field>>();
        for (var term : sort == null ? List.<String>of() : sort) {
            var parts = term.split(":", -1);
            var direction = parts.length > 1 ? parts[1] : "asc";
            if (!PetQuery.SORT_FIELDS.contains(parts[0]) || !(direction.equals("asc") || direction.equals("desc"))) {
                throw new InvalidRequestException("sort: field:asc or field:desc, the field one of "
                        + PetQuery.SORT_FIELDS);
            }
            var field = switch (parts[0]) {
            case "id" -> PetCriteria.Field.ID;
            case "customerName" -> PetCriteria.Field.CUSTOMER_NAME;
            case "speciesName" -> PetCriteria.Field.SPECIES_NAME;
            case "breedName" -> PetCriteria.Field.BREED_NAME;
            case "birth" -> PetCriteria.Field.BIRTH;
            case "size" -> PetCriteria.Field.SIZE;
            default -> PetCriteria.Field.NAME;
            };
            terms.add(direction.equals("desc") ? SortTerm.desc(field) : SortTerm.asc(field));
        }
        if (terms.size() > MAX_SORT_TERMS) {
            throw new InvalidRequestException("sort: at most " + MAX_SORT_TERMS + " terms");
        }
        return terms.isEmpty() ? List.of(SortTerm.asc(PetCriteria.Field.NAME)) : terms;
    }

    private static String text(String value) {
        return value == null ? "" : value;
    }
}
