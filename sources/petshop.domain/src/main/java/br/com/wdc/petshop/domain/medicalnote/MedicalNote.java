package br.com.wdc.petshop.domain.medicalnote;

import java.time.LocalDateTime;
import java.util.List;

import br.com.wdc.framework.commons.serialization.KeyedEntity;
import br.com.wdc.petshop.domain.pet.Pet;
import br.com.wdc.petshop.domain.user.User;

/** A medical note of a pet, written by a veterinarian. */
public class MedicalNote implements KeyedEntity {

    private Long id;

    public Long id() {
        return id;
    }

    public MedicalNote withId(Long id) {
        this.id = id;
        return this;
    }

    /** By key. */
    private Pet pet;

    public Pet pet() {
        return pet;
    }

    public MedicalNote withPet(Pet pet) {
        this.pet = pet;
        return this;
    }

    /** When it was written, the store's wall clock. */
    private LocalDateTime date;

    public LocalDateTime date() {
        return date;
    }

    public MedicalNote withDate(LocalDateTime date) {
        this.date = date;
        return this;
    }

    /** Its author, by key (no foreign key: a user may be deleted). */
    private User vet;

    public User vet() {
        return vet;
    }

    public MedicalNote withVet(User vet) {
        this.vet = vet;
        return this;
    }

    /** Sanitized on the way in. Translated. */
    private String html;

    public String html() {
        return html;
    }

    public MedicalNote withHtml(String html) {
        this.html = html;
        return this;
    }

    /** Its attached files, in order (owned: written with the note). */
    private List<MedicalNoteAttachment> attachments;

    public List<MedicalNoteAttachment> attachments() {
        return attachments;
    }

    public MedicalNote withAttachments(List<MedicalNoteAttachment> attachments) {
        this.attachments = attachments;
        return this;
    }

    @Override
    public Long key() {
        return id;
    }
}
