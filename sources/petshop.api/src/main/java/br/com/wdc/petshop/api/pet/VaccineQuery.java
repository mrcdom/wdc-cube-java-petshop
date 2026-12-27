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
import br.com.wdc.framework.api.ParamType;
import br.com.wdc.petshop.api.pet.PetStructs.VaccineRow;

/** A pet's vaccines, the most recent first. */
public final class VaccineQuery implements ApiAction<VaccineQuery.Outcome> {

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    /**
     * What it answers.
     *
     * @param vaccines the vaccines
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(List<VaccineRow> vaccines, ApiTiming timing) {
    }

    private final Long petId;

    public VaccineQuery() {
        this(null);
    }

    private VaccineQuery(Long petId) {
        this.petId = petId;
    }

    /** The pet. */
    public VaccineQuery withPetId(Long petId) {
        return new VaccineQuery(petId);
    }

    public Long petId() {
        return petId;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /** {@code GET /pets/{petId}/vaccines}. */
    public static final class Contract extends ActionContract<VaccineQuery, List<VaccineRow>, Outcome> {

        private final ActionParam<Long> petId = path("petId", ParamType.LONG, "The pet");

        private Contract() {
            super(HttpMethod.GET, "/pets/{petId}/vaccines", "pet",
                    "A pet's vaccines",
                    ActionAnswer.listOf(VaccineRow.CODEC, VaccineRow.class),
                    PetStructs.Error.PET_NOT_FOUND);
        }

        @Override
        protected void write(ActionRequest request, VaccineQuery action) {
            request.set(this.petId, action.petId());
        }

        @Override
        protected VaccineQuery read(ActionRequest request) {
            return new VaccineQuery()
                    .withPetId(request.get(this.petId));
        }

        @Override
        protected Outcome outcome(ApiReply<List<VaccineRow>> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
