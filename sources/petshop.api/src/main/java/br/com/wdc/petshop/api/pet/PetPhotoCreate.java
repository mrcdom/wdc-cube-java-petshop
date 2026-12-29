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
import br.com.wdc.petshop.api.file.FileStructs.NewFile;
import br.com.wdc.petshop.api.file.FileStructs.Uploads;
import br.com.wdc.petshop.api.file.FileStructs;
import br.com.wdc.petshop.api.pet.PetStructs.PetRow;
import br.com.wdc.petshop.api.user.UserStructs.Profile;

/**
 * Adds photos to a pet (profiles MANAGER, RECEPTIONIST, VETERINARIAN or GROOMER): PNG, JPEG, GIF or WebP; the first
 * becomes the main one when there is none.
 */
public final class PetPhotoCreate implements ApiAction<PetPhotoCreate.Outcome> {

    /** Who may carry it out. */
    public static final Set<String> ROLES = Profile.roles(PetStructs.PHOTOGRAPHERS);

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final Long petId;

    private final List<NewFile> files;

    public PetPhotoCreate() {
        this(null, null);
    }

    private PetPhotoCreate(Long petId, List<NewFile> files) {
        this.petId = petId;
        this.files = files;
    }

    /** The pet. */
    public PetPhotoCreate withPetId(Long petId) {
        return new PetPhotoCreate(petId, files);
    }

    public Long petId() {
        return petId;
    }

    /** The photos. */
    public PetPhotoCreate withFiles(List<NewFile> files) {
        return new PetPhotoCreate(petId, files);
    }

    public List<NewFile> files() {
        return files;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param pet    the pet with its new photos
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(PetRow pet, ApiTiming timing) {
    }

    /** {@code POST /pets/{petId}/photos}. */
    public static final class Contract extends ActionContract<PetPhotoCreate, PetRow, Outcome> {

        private final ActionParam<Long> petId = path("petId", ParamType.LONG, "The pet");
        private final ActionBody<Uploads> files = body(Uploads.CODEC, Uploads.class,
                "The photos");

        private Contract() {
            super(HttpMethod.POST, "/pets/{petId}/photos", "pet",
                    "Adds photos to a pet (profiles MANAGER, RECEPTIONIST, VETERINARIAN or GROOMER)",
                    ActionAnswer.of(PetRow.CODEC, PetRow.class),
                    Api.Error.FORBIDDEN,
                    PetStructs.Error.PET_NOT_FOUND,
                    FileStructs.Error.NO_FILE,
                    FileStructs.Error.BAD_TYPE,
                    FileStructs.Error.TOO_LARGE);
        }

        @Override
        protected void write(ActionRequest request, PetPhotoCreate action) {
            request.set(this.petId, action.petId());
            request.setBody(this.files, new Uploads(action.files()));
        }

        @Override
        protected PetPhotoCreate read(ActionRequest request) {
            return new PetPhotoCreate()
                    .withPetId(request.get(this.petId))
                    .withFiles(request.body(this.files)
                            .files());
        }

        @Override
        protected Outcome outcome(ApiReply<PetRow> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
