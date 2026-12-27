package br.com.wdc.petshop.domain.pet;

import java.time.LocalDate;

/** A weighing of a pet: a child of the pet, written with it. */
public class PetWeight {

    private Pet pet;

    public Pet pet() {
        return pet;
    }

    public PetWeight withPet(Pet pet) {
        this.pet = pet;
        return this;
    }

    /** Its place in the list, from 1. */
    private Integer position;

    public Integer position() {
        return position;
    }

    public PetWeight withPosition(Integer position) {
        this.position = position;
        return this;
    }

    private LocalDate date;

    public LocalDate date() {
        return date;
    }

    public PetWeight withDate(LocalDate date) {
        this.date = date;
        return this;
    }

    private Integer grams;

    public Integer grams() {
        return grams;
    }

    public PetWeight withGrams(Integer grams) {
        this.grams = grams;
        return this;
    }
}
