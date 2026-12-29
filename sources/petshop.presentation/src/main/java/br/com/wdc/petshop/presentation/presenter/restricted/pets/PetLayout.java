package br.com.wdc.petshop.presentation.presenter.restricted.pets;

/**
 * How the list of pets shows them; the first, the default, stays out of the address, which writes each by its name in
 * lower camel case.
 */
public enum PetLayout {

    /** As cards with their photos. */
    CARDS,

    /** As a table. */
    GRID;
}
