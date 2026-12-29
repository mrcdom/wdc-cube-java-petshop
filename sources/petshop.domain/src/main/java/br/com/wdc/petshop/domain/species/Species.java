package br.com.wdc.petshop.domain.species;

import java.util.List;

import br.com.wdc.framework.commons.serialization.KeyedEntity;
import br.com.wdc.petshop.domain.breed.Breed;

/** A species ({@code dog}, {@code cat}, ...): a text key, a translated name, and its breeds. */
public class Species implements KeyedEntity {

    /** The key: a code ({@code dog}). */
    private String id;

    public String id() {
        return id;
    }

    public Species withId(String id) {
        this.id = id;
        return this;
    }

    /** Translated. */
    private String name;

    public String name() {
        return name;
    }

    public Species withName(String name) {
        this.name = name;
        return this;
    }

    /** Its breeds, by key. */
    private List<Breed> breeds;

    public List<Breed> breeds() {
        return breeds;
    }

    public Species withBreeds(List<Breed> breeds) {
        this.breeds = breeds;
        return this;
    }

    /** Derived, read-only: how many breeds it has. */
    private Integer breedCount;

    public Integer breedCount() {
        return breedCount;
    }

    public Species withBreedCount(Integer breedCount) {
        this.breedCount = breedCount;
        return this;
    }

    /** Derived, read-only: how many pets are of it. */
    private Integer petCount;

    public Integer petCount() {
        return petCount;
    }

    public Species withPetCount(Integer petCount) {
        this.petCount = petCount;
        return this;
    }

    @Override
    public String key() {
        return id;
    }
}
