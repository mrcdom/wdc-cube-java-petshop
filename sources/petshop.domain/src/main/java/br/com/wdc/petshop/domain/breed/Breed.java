package br.com.wdc.petshop.domain.breed;

import br.com.wdc.framework.commons.serialization.KeyedEntity;
import br.com.wdc.petshop.domain.AnimalSize;
import br.com.wdc.petshop.domain.species.Species;

/** A breed of a species, in a group of breeds: the group and the name are translated. */
public class Breed implements KeyedEntity {

    private Long id;

    public Long id() {
        return id;
    }

    public Breed withId(Long id) {
        this.id = id;
        return this;
    }

    /** Its species: the key in {@code id}. */
    private Species species;

    public Species species() {
        return species;
    }

    public Breed withSpecies(Species species) {
        this.species = species;
        return this;
    }

    /** The group of breeds ({@code Companion}, {@code Herding}). Translated. */
    private String group;

    public String group() {
        return group;
    }

    public Breed withGroup(String group) {
        this.group = group;
        return this;
    }

    /** Translated. */
    private String name;

    public String name() {
        return name;
    }

    public Breed withName(String name) {
        this.name = name;
        return this;
    }

    /** The breed's typical size: what the seed draws a pet's size around. */
    private AnimalSize size;

    public AnimalSize size() {
        return size;
    }

    public Breed withSize(AnimalSize size) {
        this.size = size;
        return this;
    }

    /** Derived, read-only: how many pets are of it. */
    private Integer petCount;

    public Integer petCount() {
        return petCount;
    }

    public Breed withPetCount(Integer petCount) {
        this.petCount = petCount;
        return this;
    }

    @Override
    public Long key() {
        return id;
    }
}
