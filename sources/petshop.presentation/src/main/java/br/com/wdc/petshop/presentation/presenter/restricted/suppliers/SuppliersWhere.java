package br.com.wdc.petshop.presentation.presenter.restricted.suppliers;

/**
 * Where the suppliers' list is: the search and the page (from 1).
 *
 * @param search {@code null} for none
 */
public record SuppliersWhere(String search, int page) {
}
