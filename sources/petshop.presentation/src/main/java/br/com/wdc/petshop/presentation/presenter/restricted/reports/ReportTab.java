package br.com.wdc.petshop.presentation.presenter.restricted.reports;

/**
 * The reports' tabs, in the bar's order; the first, the default, stays out of the address, which writes each by its
 * name in lower camel case.
 */
public enum ReportTab {

    /** The sales by day, method and seller. */
    SALES,

    /** The units, and the map by state. */
    UNITS,

    /** The services done. */
    SERVICES,

    /** The visited pets by species and breed. */
    PETS,

    /** The revenue over the catalog. */
    CATALOG,

    /** The top products in the top categories. */
    TOP,

    /** The stock's value over the catalog. */
    STOCK,

    /** How the customers came. */
    REFERRALS,

    /** What sells with a product. */
    BASKET;
}
