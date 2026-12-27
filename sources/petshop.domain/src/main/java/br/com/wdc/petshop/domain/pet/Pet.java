package br.com.wdc.petshop.domain.pet;

import java.time.LocalDate;
import java.util.List;

import br.com.wdc.framework.commons.serialization.KeyedEntity;
import br.com.wdc.petshop.domain.filerecord.FileRecord;
import br.com.wdc.petshop.domain.AnimalSize;
import br.com.wdc.petshop.domain.breed.Breed;
import br.com.wdc.petshop.domain.customer.Customer;
import br.com.wdc.petshop.domain.medicalnote.MedicalNote;
import br.com.wdc.petshop.domain.species.Species;
import br.com.wdc.petshop.domain.vaccine.Vaccine;

/** A pet of a customer. */
public class Pet implements KeyedEntity {

    private Long id;

    public Long id() {
        return id;
    }

    public Pet withId(Long id) {
        this.id = id;
        return this;
    }

    /** Its owner, by key. */
    private Customer customer;

    public Customer customer() {
        return customer;
    }

    public Pet withCustomer(Customer customer) {
        this.customer = customer;
        return this;
    }

    private String name;

    public String name() {
        return name;
    }

    public Pet withName(String name) {
        this.name = name;
        return this;
    }

    /** By key. */
    private Species species;

    public Species species() {
        return species;
    }

    public Pet withSpecies(Species species) {
        this.species = species;
        return this;
    }

    /** By key; none for an unknown breed. */
    private Breed breed;

    public Breed breed() {
        return breed;
    }

    public Pet withBreed(Breed breed) {
        this.breed = breed;
        return this;
    }

    private AnimalSize size;

    public AnimalSize size() {
        return size;
    }

    public Pet withSize(AnimalSize size) {
        this.size = size;
        return this;
    }

    private PetSex sex;

    public PetSex sex() {
        return sex;
    }

    public Pet withSex(PetSex sex) {
        this.sex = sex;
        return this;
    }

    /** Translated. */
    private String coat;

    public String coat() {
        return coat;
    }

    public Pet withCoat(String coat) {
        this.coat = coat;
        return this;
    }

    /** None when unknown. */
    private LocalDate birth;

    public LocalDate birth() {
        return birth;
    }

    public Pet withBirth(LocalDate birth) {
        this.birth = birth;
        return this;
    }

    private Boolean neutered;

    public Boolean neutered() {
        return neutered;
    }

    public Pet withNeutered(Boolean neutered) {
        this.neutered = neutered;
        return this;
    }

    /** The weighings, in order (owned: written with the pet). */
    private List<PetWeight> weights;

    public List<PetWeight> weights() {
        return weights;
    }

    public Pet withWeights(List<PetWeight> weights) {
        this.weights = weights;
        return this;
    }

    /** Its photos, in order (owned: written with the pet). */
    private List<PetPhoto> photos;

    public List<PetPhoto> photos() {
        return photos;
    }

    public Pet withPhotos(List<PetPhoto> photos) {
        this.photos = photos;
        return this;
    }

    /** By key; {@code null} when none. */
    private FileRecord mainPhoto;

    public FileRecord mainPhoto() {
        return mainPhoto;
    }

    public Pet withMainPhoto(FileRecord mainPhoto) {
        this.mainPhoto = mainPhoto;
        return this;
    }

    /** By key. */
    private Pet father;

    public Pet father() {
        return father;
    }

    public Pet withFather(Pet father) {
        this.father = father;
        return this;
    }

    /** By key. */
    private Pet mother;

    public Pet mother() {
        return mother;
    }

    public Pet withMother(Pet mother) {
        this.mother = mother;
        return this;
    }

    /** Translated. */
    private String allergies;

    public String allergies() {
        return allergies;
    }

    public Pet withAllergies(String allergies) {
        this.allergies = allergies;
        return this;
    }

    /** Its vaccines. */
    private List<Vaccine> vaccines;

    public List<Vaccine> vaccines() {
        return vaccines;
    }

    public Pet withVaccines(List<Vaccine> vaccines) {
        this.vaccines = vaccines;
        return this;
    }

    /** Its medical notes. */
    private List<MedicalNote> medicalNotes;

    public List<MedicalNote> medicalNotes() {
        return medicalNotes;
    }

    public Pet withMedicalNotes(List<MedicalNote> medicalNotes) {
        this.medicalNotes = medicalNotes;
        return this;
    }

    @Override
    public Long key() {
        return id;
    }
}
