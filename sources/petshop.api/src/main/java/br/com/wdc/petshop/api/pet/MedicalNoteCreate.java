package br.com.wdc.petshop.api.pet;

import java.util.List;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionBody;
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
import br.com.wdc.petshop.api.pet.MedicalNoteQuery.MedicalNoteRow;
import io.swagger.v3.oas.annotations.media.Schema;

/** Writes in a pet's medical record (a veterinarian or a manager): the HTML sanitized, the attachments stored files. */
public final class MedicalNoteCreate implements ApiAction<MedicalNoteCreate.Outcome> {

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final Long petId;

    private final NewMedicalNote note;

    public MedicalNoteCreate() {
        this(null, null);
    }

    private MedicalNoteCreate(Long petId, NewMedicalNote note) {
        this.petId = petId;
        this.note = note;
    }

    /** The pet. */
    public MedicalNoteCreate withPetId(Long petId) {
        return new MedicalNoteCreate(petId, note);
    }

    public Long petId() {
        return petId;
    }

    /** The note. */
    public MedicalNoteCreate withNote(NewMedicalNote note) {
        return new MedicalNoteCreate(petId, note);
    }

    public NewMedicalNote note() {
        return note;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param note   the note written
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(MedicalNoteRow note, ApiTiming timing) {
    }

    /**
     * What a note writes
     *
     * @param html          the note, HTML (sanitized when written), 1 to 50,000 characters
     * @param attachmentIds its attachments, stored files
     */
    @Schema(description = "What a note writes")
    @JsonRecord
    public record NewMedicalNote(
            @Schema(description = "The note, HTML (sanitized when written), 1 to 50,000 characters") String html,
            @Schema(description = "Its attachments, stored files") List<Long> attachmentIds) {

        public static final JsonCodec<NewMedicalNote> CODEC = MedicalNoteCreateNewMedicalNoteCodec.INSTANCE;
    }

    /** {@code POST /pets/{petId}/medical-notes}. */
    public static final class Contract extends ActionContract<MedicalNoteCreate, MedicalNoteRow, Outcome> {

        private final ActionParam<Long> petId = path("petId", ParamType.LONG, "The pet");
        private final ActionBody<NewMedicalNote> note = body(NewMedicalNote.CODEC, NewMedicalNote.class, "The note");

        private Contract() {
            super(HttpMethod.POST, "/pets/{petId}/medical-notes", "pet",
                    "Writes in a pet's medical record (profiles VETERINARIAN or MANAGER)",
                    ActionAnswer.of(MedicalNoteRow.CODEC, MedicalNoteRow.class),
                    PetStructs.Error.VET_ONLY,
                    PetStructs.Error.PET_NOT_FOUND,
                    PetStructs.Error.INVALID_NOTE,
                    PetStructs.Error.ATTACHMENT_MISSING);
        }

        @Override
        protected void write(ActionRequest request, MedicalNoteCreate action) {
            request.set(this.petId, action.petId());
            request.setBody(this.note, action.note());
        }

        @Override
        protected MedicalNoteCreate read(ActionRequest request) {
            return new MedicalNoteCreate()
                    .withPetId(request.get(this.petId))
                    .withNote(request.body(this.note));
        }

        @Override
        protected Outcome outcome(ApiReply<MedicalNoteRow> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
