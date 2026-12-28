package br.com.wdc.petshop.api.pet;

import java.util.Set;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionParam;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.Api;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.framework.api.ParamType;
import br.com.wdc.petshop.api.user.UserStructs.Profile;

/**
 * Deletes a pet with no visit on record; its vaccines and medical notes go along, its offspring lose it as a parent
 * (profiles MANAGER or RECEPTIONIST).
 */
public final class PetDelete implements ApiAction<PetDelete.Outcome> {

    /** Who may carry it out. */
    public static final Set<String> ROLES = Profile.roles(PetStructs.DELETERS);

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final Long petId;

    public PetDelete() {
        this(null);
    }

    private PetDelete(Long petId) {
        this.petId = petId;
    }

    /** The pet. */
    public PetDelete withPetId(Long petId) {
        return new PetDelete(petId);
    }

    public Long petId() {
        return petId;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers: no body.
     *
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(ApiTiming timing) {
    }

    /** {@code DELETE /pets/{petId}}. */
    public static final class Contract extends ActionContract<PetDelete, Void, Outcome> {

        private final ActionParam<Long> petId = path("petId", ParamType.LONG, "The pet");

        private Contract() {
            super(HttpMethod.DELETE, "/pets/{petId}", "pet",
                    "Deletes a pet (profiles MANAGER or RECEPTIONIST)",
                    ActionAnswer.none(),
                    Api.Error.FORBIDDEN,
                    PetStructs.Error.PET_NOT_FOUND,
                    PetStructs.Error.PET_IN_USE);
        }

        @Override
        protected void write(ActionRequest request, PetDelete action) {
            request.set(this.petId, action.petId());
        }

        @Override
        protected PetDelete read(ActionRequest request) {
            return new PetDelete()
                    .withPetId(request.get(this.petId));
        }

        @Override
        protected Outcome outcome(ApiReply<Void> reply) {
            return new Outcome(reply.timing());
        }
    }
}
