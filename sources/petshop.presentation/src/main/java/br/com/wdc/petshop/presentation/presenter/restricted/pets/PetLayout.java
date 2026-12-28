package br.com.wdc.petshop.presentation.presenter.restricted.pets;

import br.com.wdc.petshop.presentation.Coded;

/** How the list of pets shows them; the first, the default, stays out of the address. */
public enum PetLayout implements Coded {

    /** As cards with their photos. */
    CARDS("cards"),

    /** As a table. */
    GRID("grid");

    private final String code;

    PetLayout(String code) {
        this.code = code;
    }

    @Override
    public String code() {
        return this.code;
    }
}
