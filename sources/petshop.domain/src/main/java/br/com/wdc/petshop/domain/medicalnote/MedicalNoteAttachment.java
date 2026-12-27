package br.com.wdc.petshop.domain.medicalnote;

import br.com.wdc.petshop.domain.filerecord.FileRecord;

/** A file attached to a medical note: a child of the note, written with it. */
public class MedicalNoteAttachment {

    private MedicalNote note;

    public MedicalNote note() {
        return note;
    }

    public MedicalNoteAttachment withNote(MedicalNote note) {
        this.note = note;
        return this;
    }

    /** Its place in the list, from 1. */
    private Integer position;

    public Integer position() {
        return position;
    }

    public MedicalNoteAttachment withPosition(Integer position) {
        this.position = position;
        return this;
    }

    /** By key; no foreign key. */
    private FileRecord file;

    public FileRecord file() {
        return file;
    }

    public MedicalNoteAttachment withFile(FileRecord file) {
        this.file = file;
        return this;
    }
}
