package br.com.wdc.petshop.api.pet;

import java.util.List;
import java.util.Set;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionBody;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionParam;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.Api;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.framework.api.ParamType;
import br.com.wdc.petshop.api.pet.PetStructs.VaccineFields;
import br.com.wdc.petshop.api.pet.PetStructs.VaccineList;
import br.com.wdc.petshop.api.pet.PetStructs.VaccineRow;
import br.com.wdc.petshop.api.user.UserStructs.Profile;

/**
 * Replaces a pet's vaccines (profiles MANAGER, RECEPTIONIST or VETERINARIAN): those without a key are new, the missing
 * ones go.
 */
public final class VaccineReplace implements ApiAction<VaccineReplace.Outcome> {

    /** Who may carry it out. */
    public static final Set<String> ROLES = Profile.roles(PetStructs.WRITERS);

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final Long petId;

    private final List<VaccineFields> vaccines;

    public VaccineReplace() {
        this(null, null);
    }

    private VaccineReplace(Long petId, List<VaccineFields> vaccines) {
        this.petId = petId;
        this.vaccines = vaccines;
    }

    /** The pet. */
    public VaccineReplace withPetId(Long petId) {
        return new VaccineReplace(petId, vaccines);
    }

    public Long petId() {
        return petId;
    }

    /** The whole list. */
    public VaccineReplace withVaccines(List<VaccineFields> vaccines) {
        return new VaccineReplace(petId, vaccines);
    }

    public List<VaccineFields> vaccines() {
        return vaccines;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param vaccines the vaccines as they now stand, the most recent first
     * @param timing   how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(List<VaccineRow> vaccines, ApiTiming timing) {
    }

    /** {@code PUT /pets/{petId}/vaccines}. */
    public static final class Contract extends ActionContract<VaccineReplace, List<VaccineRow>, Outcome> {

        private final ActionParam<Long> petId = path("petId", ParamType.LONG, "The pet");
        private final ActionBody<VaccineList> vaccines = body(VaccineList.CODEC, VaccineList.class,
                "The whole list");

        private Contract() {
            super(HttpMethod.PUT, "/pets/{petId}/vaccines", "pet",
                    "Replaces a pet's vaccines (profiles MANAGER, RECEPTIONIST or VETERINARIAN)",
                    ActionAnswer.listOf(VaccineRow.CODEC, VaccineRow.class),
                    Api.Error.FORBIDDEN,
                    PetStructs.Error.PET_NOT_FOUND,
                    PetStructs.Error.VACCINE_NOT_OF_PET,
                    PetStructs.Error.INVALID_VACCINE,
                    PetStructs.Error.VACCINE_NEXT_BEFORE);
        }

        @Override
        protected void write(ActionRequest request, VaccineReplace action) {
            request.set(this.petId, action.petId());
            request.setBody(this.vaccines, new VaccineList(action.vaccines()));
        }

        @Override
        protected VaccineReplace read(ActionRequest request) {
            return new VaccineReplace()
                    .withPetId(request.get(this.petId))
                    .withVaccines(request.body(this.vaccines)
                            .vaccines());
        }

        @Override
        protected Outcome outcome(ApiReply<List<VaccineRow>> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
