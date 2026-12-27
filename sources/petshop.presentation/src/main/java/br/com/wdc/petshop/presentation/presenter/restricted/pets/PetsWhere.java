package br.com.wdc.petshop.presentation.presenter.restricted.pets;

/**
 * Where the pet list is: the search, the species, the size, the page (from 1) and the view.
 *
 * @param search  {@code null} for none
 * @param species {@code null} for every one
 * @param size    {@code null} for every one
 * @param view    {@code cards} or {@code grid}
 */
public record PetsWhere(String search, String species, String size, int page, String view) {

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
        return new PetsWhere(this.search, this.species, this.size, 1, "cards");
    }
}
