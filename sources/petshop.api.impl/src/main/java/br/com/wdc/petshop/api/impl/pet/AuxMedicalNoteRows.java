package br.com.wdc.petshop.api.impl.pet;

import static br.com.wdc.framework.domain.projection.ProjectionValues.PV;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import br.com.wdc.petshop.api.impl.file.AuxFileStorage;
import br.com.wdc.petshop.api.pet.MedicalNoteQuery.MedicalNoteRow;
import br.com.wdc.petshop.domain.filerecord.FileRecord;
import br.com.wdc.petshop.domain.medicalnote.MedicalNote;
import br.com.wdc.petshop.domain.medicalnote.MedicalNoteAttachment;
import br.com.wdc.petshop.domain.pet.Pet;
import br.com.wdc.petshop.domain.user.User;

/** A medical note as the actions answer it. */
final class AuxMedicalNoteRows {

    static final DateTimeFormatter MINUTE = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

    private AuxMedicalNoteRows() {
    }

    /** What a note's row reads: the note, its author's name, its attachments' records. */
    static MedicalNote projection() {
        return new MedicalNote()
                .withId(PV.i64)
                .withPet(new Pet().withId(PV.i64))
                .withDate(LocalDateTime.MIN)
                .withVet(new User()
                        .withId(PV.i64)
                        .withName(PV.str))
                .withHtml(PV.str)
                .withAttachments(PV.singletonList(new MedicalNoteAttachment().withFile(new FileRecord()
                        .withId(PV.i64)
                        .withName(PV.str)
                        .withType(PV.str)
                        .withSize(PV.i32)), null));
    }

    static MedicalNoteRow rowOf(MedicalNote note) {
        var attachments = note.attachments() == null ? List.<MedicalNoteAttachment>of() : note.attachments();
        return new MedicalNoteRow(note.id(), note.pet() == null ? null
                : note.pet()
                        .id(),
                note.date() == null ? "" : MINUTE.format(note.date()), note.vet() == null ? null
                        : note.vet()
                                .id(),
                note.vet() == null || note.vet()
                        .name() == null ? ""
                                : note.vet()
                                        .name(),
                note.html() == null ? "" : note.html(), attachments.stream()
                        .filter(attachment -> attachment.file() != null)
                        .map(attachment -> AuxFileStorage.summaryOf(attachment.file()))
                        .toList());
    }
}
