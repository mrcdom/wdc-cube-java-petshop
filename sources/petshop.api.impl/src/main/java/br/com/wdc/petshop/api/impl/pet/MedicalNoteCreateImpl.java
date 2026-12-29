package br.com.wdc.petshop.api.impl.pet;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.pet.MedicalNoteCreate;
import br.com.wdc.petshop.api.pet.MedicalNoteQuery.MedicalNoteRow;
import br.com.wdc.petshop.api.pet.PetStructs;
import br.com.wdc.petshop.api.user.UserStructs.Profile;
import br.com.wdc.petshop.domain.filerecord.FileRecord;
import br.com.wdc.petshop.domain.filerecord.FileRecordCriteria;
import br.com.wdc.petshop.domain.filerecord.FileRecordRepository;
import br.com.wdc.petshop.domain.medicalnote.MedicalNote;
import br.com.wdc.petshop.domain.medicalnote.MedicalNoteAttachment;
import br.com.wdc.petshop.domain.medicalnote.MedicalNoteRepository;
import br.com.wdc.petshop.domain.pet.Pet;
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
        if (!Profile.holds(user.roles(), PetStructs.NOTE_WRITERS)) {
            throw new ApiException(PetStructs.Error.VET_ONLY);
        }
        var ambient = PetshopAmbients.of(context);
        var petId = new AuxPetLookup(ambient).require(action.petId());
        var note = action.note();
        var html = AuxNoteHtml.sanitized(note == null ? "" : note.html());
        if (html.isBlank() || html.length() > MAX_HTML) {
            throw new ApiException(PetStructs.Error.INVALID_NOTE);
        }
        var files = FileRecordRepository.BEAN.get();
        var attachments = note.attachmentIds() == null ? List.<Long>of() : note.attachmentIds();
        // every attachment there, in one query; the first missing one named
        var asked = attachments.stream()
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (attachments.contains(null) || !asked.isEmpty() && files.count(new FileRecordCriteria().fileId()
                .in(asked)) != asked.size()) {
            throw new ApiException(PetStructs.Error.ATTACHMENT_MISSING, Map.of("id", String.valueOf(missingOf(attachments,
                    files))));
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
        return AuxMedicalNoteRows.rowOf(notes.fetchById(written.id(), AuxMedicalNoteRows.projection()));
    }

    /** The first attachment that is not there, in their order, to name it; {@code null} for a missing key. */
    private static Long missingOf(List<Long> attachments, FileRecordRepository files) {
        var there = new HashSet<Long>();
        files.fetch(new FileRecordCriteria().fileId()
                .in(attachments.stream()
                        .filter(Objects::nonNull)
                        .toList())
                .withProjection(new FileRecord().withId(
                        ProjectionValues.INSTANCE.i64)))
                .forEach(file -> there.add(file.id()));
        return attachments.stream()
                .filter(id -> id == null || !there.contains(id))
                .findFirst()
                .orElse(null);
    }
}
