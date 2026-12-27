package br.com.wdc.petshop.domain.vaccine;

import java.time.LocalDate;

import br.com.wdc.framework.commons.serialization.KeyedEntity;
import br.com.wdc.petshop.domain.pet.Pet;

/** A vaccine applied to a pet. */
public class Vaccine implements KeyedEntity {

    private Long id;

    public Long id() {
        return id;
    }

    public Vaccine withId(Long id) {
        this.id = id;
        return this;
    }

    /** By key. */
    private Pet pet;

    public Pet pet() {
        return pet;
    }

    public Vaccine withPet(Pet pet) {
        this.pet = pet;
        return this;
    }

    /** Translated. */
    private String name;

    public String name() {
        return name;
    }

    public Vaccine withName(String name) {
        this.name = name;
        return this;
    }

    /** The day it was applied. */
    private LocalDate date;

    public LocalDate date() {
        return date;
    }

    public Vaccine withDate(LocalDate date) {
        this.date = date;
        return this;
    }

    private String batch;

    public String batch() {
        return batch;
    }

    public Vaccine withBatch(String batch) {
        this.batch = batch;
        return this;
    }

    /** The next dose; none when there is no other. */
    private LocalDate next;

    public LocalDate next() {
        return next;
    }

    public Vaccine withNext(LocalDate next) {
        this.next = next;
        return this;
    }

    @Override
    public Long key() {
        return id;
    }
}
