package br.com.wdc.petshop.presentation.presenter.restricted.structs;

import java.util.Objects;

import br.com.wdc.framework.cube.Download;
import br.com.wdc.petshop.api.pet.PetStructs.AnimalSize;
import br.com.wdc.petshop.api.pet.PetStructs.PetRow;
import br.com.wdc.petshop.api.pet.PetStructs.Sex;
import br.com.wdc.petshop.presentation.component.picture.Pictures;

/** A pet as its card (and its row of the grid) shows it: the view words the codes and the age. */
public class PetCard {

    public Long id;

    public String name;

    /** dog, cat... */
    public String speciesId;

    public String speciesName;

    /** Empty when none. */
    public String breedName;

    /** M or F. */
    public Sex sex;

    /** S, M, L or XL. */
    public AnimalSize size;

    /** {@code YYYY-MM-DD}; {@code null} when unknown. */
    public String birth;

    public Boolean neutered;

    public String customerName;

    /** Its main photo, or its drawn portrait. */
    public Download picture;

    public PetCard() {
        // a row the presenter fills field by field
    }

    /** The card of {@code row}, its picture from {@code pictures}. */
    public static PetCard of(PetRow row, Pictures pictures) {
        var card = new PetCard();
        card.id = row.id();
        card.name = row.name();
        card.speciesId = row.speciesId();
        card.speciesName = row.speciesName();
        card.breedName = row.breedName();
        card.sex = row.sex();
        card.size = row.size();
        card.birth = row.birth();
        card.neutered = row.neutered();
        card.customerName = row.customerName();
        var main = row.photos()
                .stream()
                .filter(photo -> Objects.equals(photo.id(), row.mainPhotoId()))
                .findFirst()
                .orElse(null);
        card.picture = pictures.pet(row.id(), main == null ? null : main.id(), main == null ? null : main.type());
        return card;
    }

    /** Equal by value (the picture by identity: the same picture is the same download). */
    @Override
    public boolean equals(Object other) {
        return other instanceof PetCard that && Objects.equals(this.id, that.id) && Objects.equals(this.name, that.name)
                && Objects.equals(this.speciesId, that.speciesId) && Objects.equals(this.speciesName, that.speciesName)
                && Objects.equals(this.breedName, that.breedName) && Objects.equals(this.sex, that.sex) && Objects
                        .equals(this.size, that.size)
                && Objects.equals(this.birth, that.birth) && Objects.equals(
                        this.neutered, that.neutered)
                && Objects.equals(this.customerName, that.customerName)
                && this.picture == that.picture;
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.id, this.name, this.speciesId, this.speciesName, this.breedName, this.sex, this.size,
                this.birth, this.neutered, this.customerName);
    }
}
