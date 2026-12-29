package br.com.wdc.petshop.api.pet;

import java.util.List;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionParam;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.framework.api.JsonCodec;
import br.com.wdc.framework.api.JsonRecord;
import br.com.wdc.framework.api.ParamType;
import br.com.wdc.petshop.api.pet.PetStructs.Sex;
import io.swagger.v3.oas.annotations.media.Schema;

/** A pet's pedigree: the pet, its ancestors to three generations and its offspring. */
public final class PedigreeGet implements ApiAction<PedigreeGet.Outcome> {

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final Long petId;

    public PedigreeGet() {
        this(null);
    }

    private PedigreeGet(Long petId) {
        this.petId = petId;
    }

    /** The pet. */
    public PedigreeGet withPetId(Long petId) {
        return new PedigreeGet(petId);
    }

    public Long petId() {
        return petId;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param pedigree the pedigree
     * @param timing   how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(Pedigree pedigree, ApiTiming timing) {
    }

    /**
     * A pet's pedigree
     *
     * @param pet      the pet, with three generations of ancestors
     * @param children its offspring, by name
     */
    @Schema(description = "A pet's pedigree")
    @JsonRecord
    public record Pedigree(
            @Schema(description = "The pet, with three generations of ancestors") PedigreeNode pet,
            @Schema(description = "Its offspring, by name") List<PedigreeChild> children) {

        public static final JsonCodec<Pedigree> CODEC = PedigreeGetPedigreeCodec.INSTANCE;
    }

    /**
     * A pet in a pedigree, with its parents
     *
     * @param id          the pet's key
     * @param name        the name
     * @param sex         M or F
     * @param breedName   the breed's name, in the request's language; empty when none
     * @param birth       the birth day, YYYY-MM-DD; null when unknown
     * @param mainPhotoId the main photo; null when none
     * @param father      the father; null when unknown or past the generations
     * @param mother      the mother; null when unknown or past the generations
     */
    @Schema(description = "A pet in a pedigree, with its parents")
    @JsonRecord
    public record PedigreeNode(
            @Schema(description = "The pet's key") Long id,
            @Schema(description = "The name") String name,
            @Schema(description = "M or F") Sex sex,
            @Schema(description = "The breed's name, in the request's language; empty when none") String breedName,
            @Schema(description = "The birth day, YYYY-MM-DD; null when unknown") String birth,
            @Schema(description = "The main photo; null when none") Long mainPhotoId,
            @Schema(description = "The father; null when unknown or past the generations") PedigreeNode father,
            @Schema(description = "The mother; null when unknown or past the generations") PedigreeNode mother) {

        public static final JsonCodec<PedigreeNode> CODEC = PedigreeGetPedigreeNodeCodec.INSTANCE;
    }

    /**
     * An offspring of the pet
     *
     * @param id          the pet's key
     * @param name        the name
     * @param sex         M or F
     * @param birth       the birth day, YYYY-MM-DD; null when unknown
     * @param mainPhotoId the main photo; null when none
     */
    @Schema(description = "An offspring of the pet")
    @JsonRecord
    public record PedigreeChild(
            @Schema(description = "The pet's key") Long id,
            @Schema(description = "The name") String name,
            @Schema(description = "M or F") Sex sex,
            @Schema(description = "The birth day, YYYY-MM-DD; null when unknown") String birth,
            @Schema(description = "The main photo; null when none") Long mainPhotoId) {

        public static final JsonCodec<PedigreeChild> CODEC = PedigreeGetPedigreeChildCodec.INSTANCE;
    }

    /** {@code GET /pets/{petId}/pedigree}. */
    public static final class Contract extends ActionContract<PedigreeGet, Pedigree, Outcome> {

        private final ActionParam<Long> petId = path("petId", ParamType.LONG, "The pet");

        private Contract() {
            super(HttpMethod.GET, "/pets/{petId}/pedigree", "pet",
                    "A pet's pedigree",
                    ActionAnswer.of(Pedigree.CODEC, Pedigree.class),
                    PetStructs.Error.PET_NOT_FOUND);
        }

        @Override
        protected void write(ActionRequest request, PedigreeGet action) {
            request.set(this.petId, action.petId());
        }

        @Override
        protected PedigreeGet read(ActionRequest request) {
            return new PedigreeGet().withPetId(request.get(this.petId));
        }

        @Override
        protected Outcome outcome(ApiReply<Pedigree> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
