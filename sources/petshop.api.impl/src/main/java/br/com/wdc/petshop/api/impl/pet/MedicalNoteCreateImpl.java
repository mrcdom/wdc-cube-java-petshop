package br.com.wdc.petshop.api.impl.pet;

import static br.com.wdc.framework.domain.projection.ProjectionValues.PV;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.domain.security.SecurityContext;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.pet.MedicalNoteCreate;
import br.com.wdc.petshop.api.pet.MedicalNoteQuery.MedicalNoteRow;
import br.com.wdc.petshop.api.pet.PetStructs;
import br.com.wdc.petshop.api.user.UserStructs.Profile;
import br.com.wdc.petshop.domain.filerecord.FileRecord;
import br.com.wdc.petshop.domain.filerecord.FileRecordCriteria;
import br.com.wdc.petshop.domain.filerecord.FileRecordRepository;
import br.com.wdc.petshop.domain.medicalnote.MedicalNote;
import br.com.wdc.petshop.domain.medicalnote.MedicalNoteAttachment;
import br.com.wdc.petshop.domain.pet.Pet;
import br.com.wdc.petshop.domain.user.User;

/**
 * Writes in a pet's medical record: a veterinarian or a manager only (before anything else), the HTML sanitized, the
 * attachments stored files; written now, by the caller.
 */
public final class MedicalNoteCreateImpl implements ApiCall<MedicalNoteCreate, MedicalNoteRow> {

    /** The longest note, in characters. */
    static final int MAX_HTML = 50_000;

    private final ApiContext context;

    /** Who calls: checked before the transaction opens. */
    private final SecurityContext user;

    private final Repos repos;

    MedicalNoteCreateImpl(ApiContext context) {
        this.user = context.requireUser();
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public MedicalNoteRow run(MedicalNoteCreate action) {
        if (!Profile.holds(this.user.roles(), PetStructs.NOTE_WRITERS)) {
            throw new ApiException(PetStructs.Error.VET_ONLY);
        }
        var petId = new AuxPetLookup(this.repos).require(action.petId());
        var note = action.note();
        var html = AuxNoteHtml.sanitized(note == null ? "" : note.html());
        if (html.isBlank() || html.length() > MAX_HTML) {
            throw new ApiException(PetStructs.Error.INVALID_NOTE);
        }
        var files = this.repos.files();
        var attachments = note.attachmentIds() == null ? List.<Long>of() : note.attachmentIds();
        // every attachment there, in one query; the first missing one named
        var asked = attachments.stream()
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (attachments.contains(null) || !asked.isEmpty()
                && files.count(new FileRecordCriteria().withFileId(fileId -> fileId.in(asked))) != asked.size()) {
            throw new ApiException(PetStructs.Error.ATTACHMENT_MISSING,
                    Map.of("id", String.valueOf(missingOf(attachments,
                            files))));
        }
        var notes = this.repos.medicalNotes();
        var written = new MedicalNote()
                .withPet(new Pet().withId(petId))
                .withDate(LocalDateTime.now(this.context.clock()))
                .withVet(new User().withId(this.user.userId()))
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
        files.fetch(new FileRecordCriteria()
                .withFileId(fileId -> fileId.in(attachments.stream()
                        .filter(Objects::nonNull)
                        .toList()))
                .withProjection(new FileRecord().withId(PV.i64)))
                .forEach(file -> there.add(file.id()));
        return attachments.stream()
                .filter(id -> id == null || !there.contains(id))
                .findFirst()
                .orElse(null);
    }
}
