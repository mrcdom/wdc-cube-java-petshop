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
import br.com.wdc.petshop.api.file.FileStructs.FileSummary;
import io.swagger.v3.oas.annotations.media.Schema;

/** A pet's medical notes, the most recent first, with their authors' names. */
public final class MedicalNoteQuery implements ApiAction<MedicalNoteQuery.Outcome> {

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final Long petId;

    public MedicalNoteQuery() {
        this(null);
    }

    private MedicalNoteQuery(Long petId) {
        this.petId = petId;
    }

    /** The pet. */
    public MedicalNoteQuery withPetId(Long petId) {
        return new MedicalNoteQuery(petId);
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
     * @param notes  the notes
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(List<MedicalNoteRow> notes, ApiTiming timing) {
    }

    /**
     * A note of a pet's medical record
     *
     * @param id          the note's key
     * @param petId       the pet
     * @param date        when it was written, YYYY-MM-DDTHH:MM
     * @param vetId       who wrote it
     * @param vetName     their name
     * @param html        the note, sanitized HTML
     * @param attachments its attachments, in their order
     */
    @Schema(description = "A note of a pet's medical record")
    @JsonRecord
    public record MedicalNoteRow(
            @Schema(description = "The note's key") Long id,
            @Schema(description = "The pet") Long petId,
            @Schema(description = "When it was written, YYYY-MM-DDTHH:MM") String date,
            @Schema(description = "Who wrote it") Long vetId,
            @Schema(description = "Their name") String vetName,
            @Schema(description = "The note, sanitized HTML") String html,
            @Schema(description = "Its attachments, in their order") List<FileSummary> attachments) {

        public static final JsonCodec<MedicalNoteRow> CODEC = MedicalNoteQueryMedicalNoteRowCodec.INSTANCE;
    }

    /** {@code GET /pets/{petId}/medical-notes}. */
    public static final class Contract extends ActionContract<MedicalNoteQuery, List<MedicalNoteRow>, Outcome> {

        private final ActionParam<Long> petId = path("petId", ParamType.LONG, "The pet");

        private Contract() {
            super(HttpMethod.GET, "/pets/{petId}/medical-notes", "pet",
                    "A pet's medical notes",
                    ActionAnswer.listOf(MedicalNoteRow.CODEC, MedicalNoteRow.class),
                    PetStructs.Error.PET_NOT_FOUND);
        }

        @Override
        protected void write(ActionRequest request, MedicalNoteQuery action) {
            request.set(this.petId, action.petId());
        }

        @Override
        protected MedicalNoteQuery read(ActionRequest request) {
            return new MedicalNoteQuery().withPetId(request.get(this.petId));
        }

        @Override
        protected Outcome outcome(ApiReply<List<MedicalNoteRow>> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
