package br.com.wdc.petshop.api.impl.pet;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.impl.Codes;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.pet.PetStructs;
import br.com.wdc.petshop.api.pet.PetStructs.PetFields;
import br.com.wdc.petshop.domain.AnimalSize;
import br.com.wdc.petshop.domain.breed.Breed;
import br.com.wdc.petshop.domain.breed.BreedRepository;
import br.com.wdc.petshop.domain.customer.Customer;
import br.com.wdc.petshop.domain.customer.CustomerCriteria;
import br.com.wdc.petshop.domain.customer.CustomerRepository;
import br.com.wdc.petshop.domain.filerecord.FileRecord;
import br.com.wdc.petshop.domain.pet.Pet;
import br.com.wdc.petshop.domain.pet.PetPhoto;
import br.com.wdc.petshop.domain.pet.PetRepository;
import br.com.wdc.petshop.domain.pet.PetSex;
import br.com.wdc.petshop.domain.pet.PetWeight;
import br.com.wdc.petshop.domain.species.Species;
import br.com.wdc.petshop.domain.species.SpeciesCriteria;
import br.com.wdc.petshop.domain.species.SpeciesRepository;

/**
 * Reads what a registration writes into a pet, checking each field as the TypeScript pet shop does: a customer and a
 * species that exist, a breed of the species, the name 1 to 40 letters, the coat up to 40 and the allergies up to
 * 200, a birth not in the future, parents of the species and of their sex, weighings of 1 g to 200 kg, and photos only
 * of those the pet has.
 */
final class AuxPetFieldsReader {

    /** The heaviest weighing, in grams. */
    static final int MAX_GRAMS = 200_000;

    private final ApiContext context;

    private final PetRepository pets;

    AuxPetFieldsReader(ApiContext context) {
        this.context = context;
        this.pets = PetRepository.BEAN.get()
                .with(PetshopAmbients.of(context));
    }

    /**
     * The pet the fields describe, onto {@code into} (with its key when changing one); {@code photos} are those the pet
     * has (none for a new one).
     */
    Pet read(PetFields fields, Pet into, List<Long> photos) {
        if (fields == null) {
            throw new ApiException(PetStructs.Error.INVALID_NAME);
        }
        var customerId = customerIdOf(fields);
        var speciesId = speciesIdOf(fields);
        var name = nameOf(fields);
        var breedId = breedIdOf(fields, speciesId);
        if (fields.size() == null) {
            throw new ApiException(PetStructs.Error.INVALID_SIZE);
        }
        var size = Codes.as(AnimalSize.class, fields.size());
        if (fields.sex() == null) {
            throw new ApiException(PetStructs.Error.INVALID_SEX);
        }
        var sex = Codes.as(PetSex.class, fields.sex());
        var coat = text(fields.coat(), 40, "coat");
        var allergies = text(fields.allergies(), 200, "allergies");
        var birth = birthOf(fields);
        var weights = weightsOf(fields);
        var photoIds = photoIdsOf(fields, photos);
        var mainPhotoId = fields.mainPhotoId() != null && photoIds.contains(fields.mainPhotoId()) ? fields
                .mainPhotoId() : null;
        var father = parent(fields.fatherId(), "father", PetSex.M, speciesId, into.id(), this.pets);
        var mother = parent(fields.motherId(), "mother", PetSex.F, speciesId, into.id(), this.pets);
        return into.withCustomer(new Customer().withId(customerId))
                .withName(name)
                .withSpecies(new Species().withId(speciesId))
                .withBreed(breedId == null ? null : new Breed().withId(breedId))
                .withSize(size)
                .withSex(sex)
                .withCoat(coat)
                .withBirth(birth)
                .withNeutered(Boolean.TRUE.equals(fields.neutered()))
                .withAllergies(allergies)
                .withWeights(List.copyOf(weights))
                .withPhotos(photoIds.stream()
                        .map(id -> new PetPhoto().withFile(new FileRecord().withId(id)))
                        .toList())
                .withMainPhoto(mainPhotoId == null ? null : new FileRecord().withId(mainPhotoId))
                .withFather(father == null ? null : new Pet().withId(father))
                .withMother(mother == null ? null : new Pet().withId(mother));
    }

    /** The owner: a customer there is. */
    private static long customerIdOf(PetFields fields) {
        var customerId = fields.customerId();
        if (customerId == null || CustomerRepository.BEAN.get()
                .count(new CustomerCriteria().withCustomerId(customerId)) == 0) {
            throw new ApiException(PetStructs.Error.CUSTOMER_MISSING);
        }
        return customerId;
    }

    /** The species: one of the rows of the species. */
    private static String speciesIdOf(PetFields fields) {
        var speciesId = fields.speciesId();
        if (speciesId == null || SpeciesRepository.BEAN.get()
                .count(new SpeciesCriteria().withSpeciesId(speciesId)) == 0) {
            throw new ApiException(PetStructs.Error.SPECIES_MISSING);
        }
        return speciesId;
    }

    /** The name, stripped: 1 to 40 letters. */
    private static String nameOf(PetFields fields) {
        var name = fields.name() == null ? ""
                : fields.name()
                        .strip();
        if (name.isEmpty() || name.length() > 40) {
            throw new ApiException(PetStructs.Error.INVALID_NAME);
        }
        return name;
    }

    /** The breed, of the species; {@code null} for none. */
    private static Long breedIdOf(PetFields fields, String speciesId) {
        var breedId = fields.breedId();
        if (breedId == null) {
            return null;
        }
        var pv = ProjectionValues.INSTANCE;
        var breed = BreedRepository.BEAN.get()
                .fetchById(breedId, new Breed().withId(pv.i64)
                        .withSpecies(new Species().withId(pv.str)));
        if (breed == null || breed.species() == null || !speciesId.equals(breed.species()
                .id())) {
            throw new ApiException(PetStructs.Error.BREED_NOT_OF_SPECIES);
        }
        return breedId;
    }

    /** The day of birth, not after today; {@code null} for none. */
    private LocalDate birthOf(PetFields fields) {
        var birth = day(fields.birth(), PetStructs.Error.INVALID_BIRTH);
        if (birth != null && birth.isAfter(this.context.today())) {
            throw new ApiException(PetStructs.Error.INVALID_BIRTH);
        }
        return birth;
    }

    /** The weighings, each with a day and 1 g to {@value #MAX_GRAMS} g, by day. */
    private static List<PetWeight> weightsOf(PetFields fields) {
        var weights = new ArrayList<PetWeight>();
        for (var weighing : fields.weights() == null ? List.<PetStructs.Weighing>of() : fields.weights()) {
            var date = weighing == null ? null : day(weighing.date(), PetStructs.Error.INVALID_WEIGHT);
            var grams = weighing == null ? null : weighing.grams();
            if (date == null || grams == null || grams < 1 || grams > MAX_GRAMS) {
                throw new ApiException(PetStructs.Error.INVALID_WEIGHT);
            }
            weights.add(new PetWeight().withDate(date)
                    .withGrams(grams));
        }
        weights.sort(Comparator.comparing(PetWeight::date));
        return weights;
    }

    /** The photos kept: some of those the pet has, each once. */
    private static List<Long> photoIdsOf(PetFields fields, List<Long> photos) {
        var photoIds = fields.photoIds() == null ? List.<Long>of() : fields.photoIds();
        if (!new HashSet<>(photos).containsAll(photoIds) || new HashSet<>(photoIds).size() != photoIds.size()) {
            throw new ApiException(PetStructs.Error.PHOTO_NOT_OF_PET);
        }
        return photoIds;
    }

    /** A parent: a pet of the species and of {@code sex}, not the pet itself; {@code null} for none. */
    private static Long parent(Long id, String which, PetSex sex, String speciesId, Long self, PetRepository pets) {
        if (id == null) {
            return null;
        }
        var pv = ProjectionValues.INSTANCE;
        var parent = pets.fetchById(id, new Pet().withId(pv.i64)
                .withSpecies(new Species().withId(pv.str))
                .withSex(PetSex.M));
        if (parent == null || id.equals(self) || parent.species() == null || !speciesId.equals(parent.species()
                .id()) || parent.sex() != sex) {
            throw new ApiException(PetStructs.Error.PARENT_INVALID, Map.of("parent", which, "sex", sex.name()));
        }
        return id;
    }

    private static String text(String value, int max, String field) {
        var text = value == null ? "" : value.strip();
        if (text.length() > max) {
            throw new ApiException(PetStructs.Error.TEXT_TOO_LONG, Map.of("field", field));
        }
        return text;
    }

    /** A day {@code YYYY-MM-DD}; {@code null} for none; another text, {@code error}. */
    static LocalDate day(String text, PetStructs.Error error) {
        if (text == null || text.isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(text);
        } catch (DateTimeParseException _) {
            throw new ApiException(error);
        }
    }
}
