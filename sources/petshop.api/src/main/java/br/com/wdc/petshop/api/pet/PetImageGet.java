package br.com.wdc.petshop.api.pet;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionParam;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.framework.api.ParamType;

/**
 * A pet's portrait, drawn for its species, coat and breed group (an SVG): the same pet and variant, the same drawing
 * (pet shop D36).
 */
public final class PetImageGet implements ApiAction<PetImageGet.Outcome> {

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final Long petId;

    private final Integer variant;

    public PetImageGet() {
        this(null, null);
    }

    private PetImageGet(Long petId, Integer variant) {
        this.petId = petId;
        this.variant = variant;
    }

    /** The pet. */
    public PetImageGet withPetId(Long petId) {
        return new PetImageGet(petId, variant);
    }

    public Long petId() {
        return petId;
    }

    /** The drawing's variant; 0 when absent. */
    public PetImageGet withVariant(Integer variant) {
        return new PetImageGet(petId, variant);
    }

    public Integer variant() {
        return variant;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param image  the SVG
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(byte[] image, ApiTiming timing) {
    }

    /** {@code GET /pets/{petId}/portrait}. */
    public static final class Contract extends ActionContract<PetImageGet, byte[], Outcome> {

        private final ActionParam<Long> petId = path("petId", ParamType.LONG, "The pet");
        private final ActionParam<Integer> variant = query("v", ParamType.INT,
                "The drawing's variant; 0 when absent").atLeast(0);

        private Contract() {
            super(HttpMethod.GET, "/pets/{petId}/portrait", "pet",
                    "A pet's drawn portrait (SVG)",
                    ActionAnswer.bytes(),
                    PetStructs.Error.PET_NOT_FOUND);
        }

        @Override
        protected void write(ActionRequest request, PetImageGet action) {
            request.set(this.petId, action.petId());
            request.set(this.variant, action.variant());
        }

        @Override
        protected PetImageGet read(ActionRequest request) {
            return new PetImageGet()
                    .withPetId(request.get(this.petId))
                    .withVariant(request.get(this.variant));
        }

        @Override
        protected Outcome outcome(ApiReply<byte[]> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
