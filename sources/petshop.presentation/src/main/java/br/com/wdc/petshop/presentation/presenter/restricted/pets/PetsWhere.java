package br.com.wdc.petshop.presentation.presenter.restricted.pets;

import br.com.wdc.petshop.api.pet.PetStructs.AnimalSize;

/**
 * Where the pet list is: the search, the species, the size, the page (from 1) and the view.
 *
 * @param search  {@code null} for none
 * @param species {@code null} for every one
 * @param size    {@code null} for every one
 * @param view    how the list shows them
 */
public record PetsWhere(String search, String species, AnimalSize size, int page, PetLayout view) {

    /** The same filters, on another page. */
    public PetsWhere onPage(int page) {
        return new PetsWhere(this.search, this.species, this.size, page, this.view);
    }

    /** Whether a filter is on. */
    public boolean filtered() {
        return this.search != null || this.species != null || this.size != null;
    }

    /** The filters alone: what the page's counts depend on. */
    public PetsWhere filters() {
        return new PetsWhere(this.search, this.species, this.size, 1, PetLayout.CARDS);
    }
}
