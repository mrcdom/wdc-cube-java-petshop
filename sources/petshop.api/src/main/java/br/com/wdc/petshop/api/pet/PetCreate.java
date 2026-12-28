package br.com.wdc.petshop.api.pet;

import java.util.Set;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionBody;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.Api;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.petshop.api.pet.PetStructs.PetFields;
import br.com.wdc.petshop.api.pet.PetStructs.PetRow;
import br.com.wdc.petshop.api.user.UserStructs.Profile;

/** Registers a pet (profiles MANAGER, RECEPTIONIST or VETERINARIAN): with no photos; they come apart. */
public final class PetCreate implements ApiAction<PetCreate.Outcome> {

    /** Who may carry it out. */
    public static final Set<String> ROLES = Profile.roles(PetStructs.WRITERS);

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final PetFields fields;

    public PetCreate() {
        this(null);
    }

    private PetCreate(PetFields fields) {
        this.fields = fields;
    }

    /** What the registration writes. */
    public PetCreate withFields(PetFields fields) {
        return new PetCreate(fields);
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
     * @param pet the pet registered
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(PetRow pet, ApiTiming timing) {
    }

    /** {@code POST /pets}. */
    public static final class Contract extends ActionContract<PetCreate, PetRow, Outcome> {

        private final ActionBody<PetFields> fields = body(PetFields.CODEC, PetFields.class,
                "What the registration writes");

        private Contract() {
            super(HttpMethod.POST, "/pets", "pet",
                    "Registers a pet (profiles MANAGER, RECEPTIONIST or VETERINARIAN)",
                    ActionAnswer.of(PetRow.CODEC, PetRow.class),
                    Api.Error.FORBIDDEN,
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
        protected void write(ActionRequest request, PetCreate action) {
            request.setBody(this.fields, action.fields());
        }

        @Override
        protected PetCreate read(ActionRequest request) {
            return new PetCreate()
                    .withFields(request.body(this.fields));
        }

        @Override
        protected Outcome outcome(ApiReply<PetRow> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
