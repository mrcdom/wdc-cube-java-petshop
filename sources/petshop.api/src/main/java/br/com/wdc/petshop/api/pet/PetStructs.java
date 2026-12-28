package br.com.wdc.petshop.api.pet;

import java.util.List;
import java.util.Set;

import br.com.wdc.framework.api.ApiError;
import br.com.wdc.framework.api.Codecs;
import br.com.wdc.framework.api.JsonCodec;
import br.com.wdc.framework.api.ParamType;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectInput;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectOutput;
import br.com.wdc.petshop.api.file.FileStructs.FileSummary;
import br.com.wdc.petshop.api.user.UserStructs.Profile;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * What more than one action of the subject {@code pet} uses: who may do what, its errors,
         the pet's row and what a registration writes.
 */
public final class PetStructs {

    /** Who registers and changes pets, and their vaccines. */
    public static final Set<Profile> WRITERS = Set.of(Profile.MANAGER, Profile.RECEPTIONIST, Profile.VETERINARIAN);

    /** Who deletes pets. */
    public static final Set<Profile> DELETERS = Set.of(Profile.MANAGER, Profile.RECEPTIONIST);

    /** Who adds photos of pets. */
    public static final Set<Profile> PHOTOGRAPHERS = Set.of(Profile.MANAGER, Profile.RECEPTIONIST, Profile.VETERINARIAN, Profile.GROOMER);

    /** Who writes in the medical notes. */
    public static final Set<Profile> NOTE_WRITERS = Set.of(Profile.MANAGER, Profile.VETERINARIAN);

    private PetStructs() {
    }

    /** The fields a list of pets orders by: the criteria's fields of the same names. */
    public enum PetSort {

        /** Its id. */
        ID,

        /** Its name. */
        NAME,

        /** Its customer's name. */
        CUSTOMER_NAME,

        /** Its species' name. */
        SPECIES_NAME,

        /** Its breed's name. */
        BREED_NAME,

        /** Its birth. */
        BIRTH,

        /** Its size. */
        SIZE;
    }

    /** A pet's sex. */
    @Schema(description = "A pet's sex")
    public enum Sex {

        /** Male. */
        M,

        /** Female. */
        F;

        public static final JsonCodec<Sex> CODEC = Codecs.enumOf(Sex::valueOf);

        public static final ParamType<Sex> PARAM = ParamType.enumOf(values(), Sex::valueOf);
    }

    /** An animal's size, which a service's price goes by. */
    @Schema(description = "An animal's size, which a service's price goes by")
    public enum AnimalSize {

        /** Small. */
        S,

        /** Medium. */
        M,

        /** Large. */
        L,

        /** Extra large. */
        XL;

        public static final JsonCodec<AnimalSize> CODEC = Codecs.enumOf(AnimalSize::valueOf);

        public static final ParamType<AnimalSize> PARAM = ParamType.enumOf(values(), AnimalSize::valueOf);
    }

    /** The failures of the subject {@code pet}. */
    public enum Error implements ApiError {

        /** No such pet. */
        PET_NOT_FOUND(404, "No such pet."),

        /** The pet has visits on record. */
        PET_IN_USE(409, "The pet has visits on record and cannot be deleted."),

        /** Someone else writes in the medical notes. */
        VET_ONLY(403, "Only a veterinarian or a manager writes in the medical notes."),

        /** A name missing or longer than 40. */
        INVALID_NAME(400, "The name has 1 to 40 letters."),

        /** A customer that does not exist. */
        CUSTOMER_MISSING(400, "The customer does not exist."),

        /** A species that does not exist. */
        SPECIES_MISSING(400, "The species does not exist."),

        /** A breed that does not exist, or of another species. */
        BREED_NOT_OF_SPECIES(400, "The breed is not of the species."),

        /** No size: one of AnimalSize's. */
        INVALID_SIZE(400, "The size is S, M, L or XL."),

        /** No sex: M or F. */
        INVALID_SEX(400, "The sex is M or F."),

        /** The coat over 40 letters, or the allergies over 200 (its param {@code field}). */
        TEXT_TOO_LONG(400, "A text is too long."),

        /** A birth that is no day, or in the future. */
        INVALID_BIRTH(400, "The birth is a day, not in the future."),

        /** A parent that is no pet of the species and of its sex,
                or the pet itself (its params {@code parent} and {@code sex}). */
        PARENT_INVALID(400, "A parent is a pet of the same species and of the parent's sex."),

        /** A weighing without a day or out of range. */
        INVALID_WEIGHT(400, "A weighing has a day and 1 g to 200 kg."),

        /** A photo the pet does not have. */
        PHOTO_NOT_OF_PET(400, "A photo is not one of the pet's."),

        /** A vaccine of another pet (its param {@code id}). */
        VACCINE_NOT_OF_PET(400, "A vaccine is not one of the pet's."),

        /** A vaccine without a name or a day, or too long. */
        INVALID_VACCINE(400, "A vaccine has a name of 1 to 60 letters, a day and a batch of up to 30."),

        /** A next dose before the vaccination. */
        VACCINE_NEXT_BEFORE(400, "The next dose cannot be before the vaccination."),

        /** A note empty or too long. */
        INVALID_NOTE(400, "A note has 1 to 50,000 characters."),

        /** An attachment that does not exist (its param {@code id}). */
        ATTACHMENT_MISSING(400, "An attachment does not exist.");

        private final int status;

        private final String message;

        Error(int status, String message) {
            this.status = status;
            this.message = message;
        }

        @Override
        public String subject() {
            return "pet";
        }

        @Override
        public int status() {
            return this.status;
        }

        @Override
        public String message() {
            return this.message;
        }
    }

    /**
     * A pet, with its customer's, species' and breed's names
     *
     * @param id the pet's key
     * @param customerId its customer
     * @param customerName its customer's name
     * @param name the name
     * @param speciesId the species (dog, cat...)
     * @param speciesName the species' name, in the request's language
     * @param breedId the breed; null when none
     * @param breedName the breed's name, in the request's language; empty when none
     * @param size its size
     * @param sex its sex
     * @param coat the coat, in the request's language
     * @param birth the birth day, YYYY-MM-DD; null when unknown
     * @param neutered whether it is neutered
     * @param allergies the allergies, in the request's language
     * @param weights the weighings, the oldest first
     * @param photos the photos, in their order
     * @param mainPhotoId the main photo, one of the photos; null when none
     * @param fatherId the father; null when unknown
     * @param fatherName the father's name; empty when unknown
     * @param motherId the mother; null when unknown
     * @param motherName the mother's name; empty when unknown
     */
    @Schema(description = "A pet, with its customer's, species' and breed's names")
    public record PetRow(
            @Schema(description = "The pet's key") Long id,
            @Schema(description = "Its customer") Long customerId,
            @Schema(description = "Its customer's name") String customerName,
            @Schema(description = "The name") String name,
            @Schema(description = "The species (dog, cat...)") String speciesId,
            @Schema(description = "The species' name, in the request's language") String speciesName,
            @Schema(description = "The breed; null when none") Long breedId,
            @Schema(description = "The breed's name, in the request's language; empty when none") String breedName,
            @Schema(description = "Its size") AnimalSize size,
            @Schema(description = "Its sex") Sex sex,
            @Schema(description = "The coat, in the request's language") String coat,
            @Schema(description = "The birth day, YYYY-MM-DD; null when unknown") String birth,
            @Schema(description = "Whether it is neutered") Boolean neutered,
            @Schema(description = "The allergies, in the request's language") String allergies,
            @Schema(description = "The weighings, the oldest first") List<Weighing> weights,
            @Schema(description = "The photos, in their order") List<FileSummary> photos,
            @Schema(description = "The main photo, one of the photos; null when none") Long mainPhotoId,
            @Schema(description = "The father; null when unknown") Long fatherId,
            @Schema(description = "The father's name; empty when unknown") String fatherName,
            @Schema(description = "The mother; null when unknown") Long motherId,
            @Schema(description = "The mother's name; empty when unknown") String motherName) {

        public static final JsonCodec<PetRow> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, PetRow value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("id");
                Codecs.LONG.write(out, value.id);
                out.name("customerId");
                Codecs.LONG.write(out, value.customerId);
                out.name("customerName");
                Codecs.STRING.write(out, value.customerName);
                out.name("name");
                Codecs.STRING.write(out, value.name);
                out.name("speciesId");
                Codecs.STRING.write(out, value.speciesId);
                out.name("speciesName");
                Codecs.STRING.write(out, value.speciesName);
                out.name("breedId");
                Codecs.LONG.write(out, value.breedId);
                out.name("breedName");
                Codecs.STRING.write(out, value.breedName);
                out.name("size");
                AnimalSize.CODEC.write(out, value.size);
                out.name("sex");
                Sex.CODEC.write(out, value.sex);
                out.name("coat");
                Codecs.STRING.write(out, value.coat);
                out.name("birth");
                Codecs.STRING.write(out, value.birth);
                out.name("neutered");
                Codecs.BOOLEAN.write(out, value.neutered);
                out.name("allergies");
                Codecs.STRING.write(out, value.allergies);
                out.name("weights");
                Codecs.listOf(Weighing.CODEC).write(out, value.weights);
                out.name("photos");
                Codecs.listOf(FileSummary.CODEC).write(out, value.photos);
                out.name("mainPhotoId");
                Codecs.LONG.write(out, value.mainPhotoId);
                out.name("fatherId");
                Codecs.LONG.write(out, value.fatherId);
                out.name("fatherName");
                Codecs.STRING.write(out, value.fatherName);
                out.name("motherId");
                Codecs.LONG.write(out, value.motherId);
                out.name("motherName");
                Codecs.STRING.write(out, value.motherName);
                out.endObject();
            }

            @Override
            public PetRow read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                Long id = null;
                Long customerId = null;
                String customerName = null;
                String name = null;
                String speciesId = null;
                String speciesName = null;
                Long breedId = null;
                String breedName = null;
                AnimalSize size = null;
                Sex sex = null;
                String coat = null;
                String birth = null;
                Boolean neutered = null;
                String allergies = null;
                List<Weighing> weights = List.of();
                List<FileSummary> photos = List.of();
                Long mainPhotoId = null;
                Long fatherId = null;
                String fatherName = null;
                Long motherId = null;
                String motherName = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "id" -> id = Codecs.LONG.read(in);
                    case "customerId" -> customerId = Codecs.LONG.read(in);
                    case "customerName" -> customerName = Codecs.STRING.read(in);
                    case "name" -> name = Codecs.STRING.read(in);
                    case "speciesId" -> speciesId = Codecs.STRING.read(in);
                    case "speciesName" -> speciesName = Codecs.STRING.read(in);
                    case "breedId" -> breedId = Codecs.LONG.read(in);
                    case "breedName" -> breedName = Codecs.STRING.read(in);
                    case "size" -> size = AnimalSize.CODEC.read(in);
                    case "sex" -> sex = Sex.CODEC.read(in);
                    case "coat" -> coat = Codecs.STRING.read(in);
                    case "birth" -> birth = Codecs.STRING.read(in);
                    case "neutered" -> neutered = Codecs.BOOLEAN.read(in);
                    case "allergies" -> allergies = Codecs.STRING.read(in);
                    case "weights" -> weights = Codecs.listOf(Weighing.CODEC).read(in);
                    case "photos" -> photos = Codecs.listOf(FileSummary.CODEC).read(in);
                    case "mainPhotoId" -> mainPhotoId = Codecs.LONG.read(in);
                    case "fatherId" -> fatherId = Codecs.LONG.read(in);
                    case "fatherName" -> fatherName = Codecs.STRING.read(in);
                    case "motherId" -> motherId = Codecs.LONG.read(in);
                    case "motherName" -> motherName = Codecs.STRING.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new PetRow(id, customerId, customerName, name, speciesId, speciesName, breedId, breedName,
                        size, sex, coat, birth, neutered, allergies, weights, photos, mainPhotoId, fatherId,
                                fatherName, motherId, motherName);
            }
        };
    }

    /**
     * What a pet's registration writes: every field
     *
     * @param customerId its customer
     * @param name the name, 1 to 40 letters
     * @param speciesId the species
     * @param breedId the breed, of the species; null when none
     * @param size its size
     * @param sex its sex
     * @param coat the coat, up to 40 letters, in the request's language
     * @param birth the birth day, YYYY-MM-DD, not in the future; null when unknown
     * @param neutered whether it is neutered
     * @param allergies the allergies, up to 200 letters, in the request's language
     * @param weights the weighings, each of 1 g to 200 kg
     * @param photoIds the photos, in their order: of those the pet has (a new pet has none)
     * @param mainPhotoId the main photo, one of photoIds; null when none
     * @param fatherId the father: a male of the species; null when unknown
     * @param motherId the mother: a female of the species; null when unknown
     */
    @Schema(description = "What a pet's registration writes: every field")
    public record PetFields(
            @Schema(description = "Its customer") Long customerId,
            @Schema(description = "The name, 1 to 40 letters") String name,
            @Schema(description = "The species") String speciesId,
            @Schema(description = "The breed, of the species; null when none") Long breedId,
            @Schema(description = "Its size") AnimalSize size,
            @Schema(description = "Its sex") Sex sex,
            @Schema(description = "The coat, up to 40 letters, in the request's language") String coat,
            @Schema(description = "The birth day, YYYY-MM-DD, not in the future; null when unknown") String birth,
            @Schema(description = "Whether it is neutered") Boolean neutered,
            @Schema(description = "The allergies, up to 200 letters, in the request's language") String allergies,
            @Schema(description = "The weighings, each of 1 g to 200 kg") List<Weighing> weights,
            @Schema(description = "The photos, in their order: of those the pet has (a new pet has none)")
                    List<Long> photoIds,
            @Schema(description = "The main photo, one of photoIds; null when none") Long mainPhotoId,
            @Schema(description = "The father: a male of the species; null when unknown") Long fatherId,
            @Schema(description = "The mother: a female of the species; null when unknown") Long motherId) {

        public static final JsonCodec<PetFields> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, PetFields value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("customerId");
                Codecs.LONG.write(out, value.customerId);
                out.name("name");
                Codecs.STRING.write(out, value.name);
                out.name("speciesId");
                Codecs.STRING.write(out, value.speciesId);
                out.name("breedId");
                Codecs.LONG.write(out, value.breedId);
                out.name("size");
                AnimalSize.CODEC.write(out, value.size);
                out.name("sex");
                Sex.CODEC.write(out, value.sex);
                out.name("coat");
                Codecs.STRING.write(out, value.coat);
                out.name("birth");
                Codecs.STRING.write(out, value.birth);
                out.name("neutered");
                Codecs.BOOLEAN.write(out, value.neutered);
                out.name("allergies");
                Codecs.STRING.write(out, value.allergies);
                out.name("weights");
                Codecs.listOf(Weighing.CODEC).write(out, value.weights);
                out.name("photoIds");
                Codecs.listOf(Codecs.LONG).write(out, value.photoIds);
                out.name("mainPhotoId");
                Codecs.LONG.write(out, value.mainPhotoId);
                out.name("fatherId");
                Codecs.LONG.write(out, value.fatherId);
                out.name("motherId");
                Codecs.LONG.write(out, value.motherId);
                out.endObject();
            }

            @Override
            public PetFields read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                Long customerId = null;
                String name = null;
                String speciesId = null;
                Long breedId = null;
                AnimalSize size = null;
                Sex sex = null;
                String coat = null;
                String birth = null;
                Boolean neutered = null;
                String allergies = null;
                List<Weighing> weights = List.of();
                List<Long> photoIds = List.of();
                Long mainPhotoId = null;
                Long fatherId = null;
                Long motherId = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "customerId" -> customerId = Codecs.LONG.read(in);
                    case "name" -> name = Codecs.STRING.read(in);
                    case "speciesId" -> speciesId = Codecs.STRING.read(in);
                    case "breedId" -> breedId = Codecs.LONG.read(in);
                    case "size" -> size = AnimalSize.CODEC.read(in);
                    case "sex" -> sex = Sex.CODEC.read(in);
                    case "coat" -> coat = Codecs.STRING.read(in);
                    case "birth" -> birth = Codecs.STRING.read(in);
                    case "neutered" -> neutered = Codecs.BOOLEAN.read(in);
                    case "allergies" -> allergies = Codecs.STRING.read(in);
                    case "weights" -> weights = Codecs.listOf(Weighing.CODEC).read(in);
                    case "photoIds" -> photoIds = Codecs.listOf(Codecs.LONG).read(in);
                    case "mainPhotoId" -> mainPhotoId = Codecs.LONG.read(in);
                    case "fatherId" -> fatherId = Codecs.LONG.read(in);
                    case "motherId" -> motherId = Codecs.LONG.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new PetFields(customerId, name, speciesId, breedId, size, sex, coat, birth, neutered,
                        allergies, weights, photoIds, mainPhotoId, fatherId, motherId);
            }
        };
    }

    /**
     * A weighing
     *
     * @param date the day, YYYY-MM-DD
     * @param grams the weight, in grams
     */
    @Schema(description = "A weighing")
    public record Weighing(
            @Schema(description = "The day, YYYY-MM-DD") String date,
            @Schema(description = "The weight, in grams") Integer grams) {

        public static final JsonCodec<Weighing> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, Weighing value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("date");
                Codecs.STRING.write(out, value.date);
                out.name("grams");
                Codecs.INT.write(out, value.grams);
                out.endObject();
            }

            @Override
            public Weighing read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                String date = null;
                Integer grams = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "date" -> date = Codecs.STRING.read(in);
                    case "grams" -> grams = Codecs.INT.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new Weighing(date, grams);
            }
        };
    }

    /**
     * A vaccine applied to a pet
     *
     * @param id the vaccine's key
     * @param petId the pet
     * @param name the vaccine
     * @param date when it was applied, YYYY-MM-DD
     * @param batch the batch; empty when unknown
     * @param next the next dose, YYYY-MM-DD; null when none
     */
    @Schema(description = "A vaccine applied to a pet")
    public record VaccineRow(
            @Schema(description = "The vaccine's key") Long id,
            @Schema(description = "The pet") Long petId,
            @Schema(description = "The vaccine") String name,
            @Schema(description = "When it was applied, YYYY-MM-DD") String date,
            @Schema(description = "The batch; empty when unknown") String batch,
            @Schema(description = "The next dose, YYYY-MM-DD; null when none") String next) {

        public static final JsonCodec<VaccineRow> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, VaccineRow value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("id");
                Codecs.LONG.write(out, value.id);
                out.name("petId");
                Codecs.LONG.write(out, value.petId);
                out.name("name");
                Codecs.STRING.write(out, value.name);
                out.name("date");
                Codecs.STRING.write(out, value.date);
                out.name("batch");
                Codecs.STRING.write(out, value.batch);
                out.name("next");
                Codecs.STRING.write(out, value.next);
                out.endObject();
            }

            @Override
            public VaccineRow read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                Long id = null;
                Long petId = null;
                String name = null;
                String date = null;
                String batch = null;
                String next = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "id" -> id = Codecs.LONG.read(in);
                    case "petId" -> petId = Codecs.LONG.read(in);
                    case "name" -> name = Codecs.STRING.read(in);
                    case "date" -> date = Codecs.STRING.read(in);
                    case "batch" -> batch = Codecs.STRING.read(in);
                    case "next" -> next = Codecs.STRING.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new VaccineRow(id, petId, name, date, batch, next);
            }
        };
    }

    /**
     * A vaccine as the list writes it
     *
     * @param id the vaccine's key, one of the pet's; null for a new one
     * @param name the vaccine, 1 to 60 letters
     * @param date when it was applied, YYYY-MM-DD
     * @param batch the batch, up to 30 letters
     * @param next the next dose, YYYY-MM-DD, not before the date; null when none
     */
    @Schema(description = "A vaccine as the list writes it")
    public record VaccineFields(
            @Schema(description = "The vaccine's key, one of the pet's; null for a new one") Long id,
            @Schema(description = "The vaccine, 1 to 60 letters") String name,
            @Schema(description = "When it was applied, YYYY-MM-DD") String date,
            @Schema(description = "The batch, up to 30 letters") String batch,
            @Schema(description = "The next dose, YYYY-MM-DD, not before the date; null when none") String next) {

        public static final JsonCodec<VaccineFields> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, VaccineFields value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("id");
                Codecs.LONG.write(out, value.id);
                out.name("name");
                Codecs.STRING.write(out, value.name);
                out.name("date");
                Codecs.STRING.write(out, value.date);
                out.name("batch");
                Codecs.STRING.write(out, value.batch);
                out.name("next");
                Codecs.STRING.write(out, value.next);
                out.endObject();
            }

            @Override
            public VaccineFields read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                Long id = null;
                String name = null;
                String date = null;
                String batch = null;
                String next = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "id" -> id = Codecs.LONG.read(in);
                    case "name" -> name = Codecs.STRING.read(in);
                    case "date" -> date = Codecs.STRING.read(in);
                    case "batch" -> batch = Codecs.STRING.read(in);
                    case "next" -> next = Codecs.STRING.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new VaccineFields(id, name, date, batch, next);
            }
        };
    }

    /**
     * A pet's whole list of vaccines
     *
     * @param vaccines the vaccines
     */
    @Schema(description = "A pet's whole list of vaccines")
    public record VaccineList(
            @Schema(description = "The vaccines") List<VaccineFields> vaccines) {

        public static final JsonCodec<VaccineList> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, VaccineList value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("vaccines");
                Codecs.listOf(VaccineFields.CODEC).write(out, value.vaccines);
                out.endObject();
            }

            @Override
            public VaccineList read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                List<VaccineFields> vaccines = List.of();
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "vaccines" -> vaccines = Codecs.listOf(VaccineFields.CODEC).read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new VaccineList(vaccines);
            }
        };
    }
}
