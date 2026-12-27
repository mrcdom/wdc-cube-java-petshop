package br.com.wdc.petshop.api.impl.pet;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.pet.MedicalNoteCreate;
import br.com.wdc.petshop.api.pet.MedicalNoteQuery.MedicalNoteRow;
import br.com.wdc.petshop.api.pet.PetStructs;
import br.com.wdc.petshop.domain.filerecord.FileRecord;
import br.com.wdc.petshop.domain.filerecord.FileRecordCriteria;
import br.com.wdc.petshop.domain.filerecord.FileRecordRepository;
import br.com.wdc.petshop.domain.medicalnote.MedicalNote;
import br.com.wdc.petshop.domain.medicalnote.MedicalNoteAttachment;
import br.com.wdc.petshop.domain.medicalnote.MedicalNoteRepository;
import br.com.wdc.petshop.domain.pet.Pet;
import br.com.wdc.petshop.domain.pet.PetRepository;
import br.com.wdc.petshop.domain.user.User;

/**
 * Writes in a pet's medical record: a veterinarian or a manager only (before anything else), the HTML sanitized, the
 * attachments stored files; written now, by the caller.
 */
public final class MedicalNoteCreateImpl implements ApiImpl<MedicalNoteCreate, MedicalNoteRow> {

    /** The longest note, in characters. */
    static final int MAX_HTML = 50_000;

    @Override
    public MedicalNoteRow run(MedicalNoteCreate action, ApiContext context) {
        var user = context.requireUser();
        if (user.roles()
                .stream()
                .noneMatch(PetStructs.NOTE_WRITERS::contains)) {
            throw new ApiException(PetStructs.Error.VET_ONLY);
        }
        var ambient = PetshopAmbients.of(context);
        var petId = PetRows.require(PetRepository.BEAN.get()
                .with(ambient), action.petId());
        var note = action.note();
        var html = NoteHtml.sanitized(note == null ? "" : note.html());
        if (html.isBlank() || html.length() > MAX_HTML) {
            throw new ApiException(PetStructs.Error.INVALID_NOTE);
        }
        var files = FileRecordRepository.BEAN.get();
        var attachments = note.attachmentIds() == null ? List.<Long>of() : note.attachmentIds();
        for (var id : attachments) {
            if (id == null || files.count(new FileRecordCriteria().withFileId(id)) == 0) {
                throw new ApiException(PetStructs.Error.ATTACHMENT_MISSING, Map.of("id", String.valueOf(id)));
            }
        }
        var notes = MedicalNoteRepository.BEAN.get()
                .with(ambient);
        var written = new MedicalNote().withPet(new Pet().withId(petId))
                .withDate(LocalDateTime.now(context.clock())
                        .truncatedTo(ChronoUnit.SECONDS))
                .withVet(new User().withId(user.userId()))
                .withHtml(html)
                .withAttachments(attachments.stream()
                        .map(id -> new MedicalNoteAttachment().withFile(new FileRecord().withId(id)))
                        .toList());
        notes.insert(written);
        return MedicalNotes.rowOf(notes.fetchById(written.id(), MedicalNotes.projection()));
    }
}
