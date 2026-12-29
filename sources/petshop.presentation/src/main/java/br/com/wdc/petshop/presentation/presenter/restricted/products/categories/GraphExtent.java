package br.com.wdc.petshop.presentation.presenter.restricted.products.categories;

/**
 * What the categories' graph draws; the first, the default, stays out of the address, which writes each by its name in
 * lower camel case.
 */
public enum GraphExtent {

    /** The focus, its parents and its children. */
    BRANCH,

    /** Every category. */
    ALL;
}
