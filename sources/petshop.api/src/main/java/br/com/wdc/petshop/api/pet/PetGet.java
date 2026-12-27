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
import br.com.wdc.petshop.api.pet.PetStructs.PetRow;

/** A pet, with its customer's, species' and breed's names, its weighings and photos. */
public final class PetGet implements ApiAction<PetGet.Outcome> {

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    /**
     * What it answers.
     *
     * @param pet the pet
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(PetRow pet, ApiTiming timing) {
    }

    private final Long petId;

    public PetGet() {
        this(null);
    }

    private PetGet(Long petId) {
        this.petId = petId;
    }

    /** The pet. */
    public PetGet withPetId(Long petId) {
        return new PetGet(petId);
    }

    public Long petId() {
        return petId;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /** {@code GET /pets/{petId}}. */
    public static final class Contract extends ActionContract<PetGet, PetRow, Outcome> {

        private final ActionParam<Long> petId = path("petId", ParamType.LONG, "The pet");

        private Contract() {
            super(HttpMethod.GET, "/pets/{petId}", "pet",
                    "A pet",
                    ActionAnswer.of(PetRow.CODEC, PetRow.class),
                    PetStructs.Error.PET_NOT_FOUND);
        }

        @Override
        protected void write(ActionRequest request, PetGet action) {
            request.set(this.petId, action.petId());
        }

        @Override
        protected PetGet read(ActionRequest request) {
            return new PetGet()
                    .withPetId(request.get(this.petId));
        }

        @Override
        protected Outcome outcome(ApiReply<PetRow> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
