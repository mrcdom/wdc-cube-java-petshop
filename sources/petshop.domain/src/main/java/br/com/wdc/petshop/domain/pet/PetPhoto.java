package br.com.wdc.petshop.domain.pet;

import br.com.wdc.petshop.domain.filerecord.FileRecord;

/** A photo of a pet: a child of the pet, written with it. */
public class PetPhoto {

    private Pet pet;

    public Pet pet() {
        return pet;
    }

    public PetPhoto withPet(Pet pet) {
        this.pet = pet;
        return this;
    }

    /** Its place in the list, from 1. */
    private Integer position;

    public Integer position() {
        return position;
    }

    public PetPhoto withPosition(Integer position) {
        this.position = position;
        return this;
    }

    /** By key; no foreign key. */
    private FileRecord file;

    public FileRecord file() {
        return file;
    }

    public PetPhoto withFile(FileRecord file) {
        this.file = file;
        return this;
    }
}
