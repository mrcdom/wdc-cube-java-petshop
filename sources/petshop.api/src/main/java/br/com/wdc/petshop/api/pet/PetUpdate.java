package br.com.wdc.petshop.api.pet;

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
import br.com.wdc.petshop.api.pet.PetStructs.PetFields;
import br.com.wdc.petshop.api.pet.PetStructs.PetRow;
import br.com.wdc.petshop.api.user.UserStructs.Profile;

/**
 * Changes a pet's registration: every field, as a creation writes them, the photos only removed or reordered (profiles
 * MANAGER, RECEPTIONIST or VETERINARIAN).
 */
public final class PetUpdate implements ApiAction<PetUpdate.Outcome> {

    /** Who may carry it out. */
    public static final Set<String> ROLES = Profile.roles(PetStructs.WRITERS);

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final Long petId;

    private final PetFields fields;

    public PetUpdate() {
        this(null, null);
    }

    private PetUpdate(Long petId, PetFields fields) {
        this.petId = petId;
        this.fields = fields;
    }

    /** The pet. */
    public PetUpdate withPetId(Long petId) {
        return new PetUpdate(petId, fields);
    }

    public Long petId() {
        return petId;
    }

    /** What the registration writes. */
    public PetUpdate withFields(PetFields fields) {
        return new PetUpdate(petId, fields);
    }

    public PetFields fields() {
        return fields;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param pet    the pet as it now stands
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(PetRow pet, ApiTiming timing) {
    }

    /** {@code PUT /pets/{petId}}. */
    public static final class Contract extends ActionContract<PetUpdate, PetRow, Outcome> {

        private final ActionParam<Long> petId = path("petId", ParamType.LONG, "The pet");
        private final ActionBody<PetFields> fields = body(PetFields.CODEC, PetFields.class,
                "What the registration writes");

        private Contract() {
            super(HttpMethod.PUT, "/pets/{petId}", "pet",
                    "Changes a pet (profiles MANAGER, RECEPTIONIST or VETERINARIAN)",
                    ActionAnswer.of(PetRow.CODEC, PetRow.class),
                    Api.Error.FORBIDDEN,
                    PetStructs.Error.PET_NOT_FOUND,
                    PetStructs.Error.INVALID_NAME,
                    PetStructs.Error.CUSTOMER_MISSING,
                    PetStructs.Error.SPECIES_MISSING,
                    PetStructs.Error.BREED_NOT_OF_SPECIES,
                    PetStructs.Error.INVALID_SIZE,
                    PetStructs.Error.INVALID_SEX,
                    PetStructs.Error.TEXT_TOO_LONG,
                    PetStructs.Error.INVALID_BIRTH,
                    PetStructs.Error.PARENT_INVALID,
                    PetStructs.Error.INVALID_WEIGHT,
                    PetStructs.Error.PHOTO_NOT_OF_PET);
        }

        @Override
        protected void write(ActionRequest request, PetUpdate action) {
            request.set(this.petId, action.petId());
            request.setBody(this.fields, action.fields());
        }

        @Override
        protected PetUpdate read(ActionRequest request) {
            return new PetUpdate()
                    .withPetId(request.get(this.petId))
                    .withFields(request.body(this.fields));
        }

        @Override
        protected Outcome outcome(ApiReply<PetRow> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
