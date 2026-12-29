package br.com.wdc.petshop.presentation.presenter.restricted.products.detail;

/**
 * A product record's tabs; the first, the default, stays out of the address, which writes each by its name in lower
 * camel case.
 */
public enum ProductDetailTab {

    /** The product. */
    DATA,

    /** Its stock at each unit. */
    STOCK;
}
