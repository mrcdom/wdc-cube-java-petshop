package br.com.wdc.petshop.presentation.presenter.restricted.reports;

import br.com.wdc.petshop.presentation.Coded;

/** The reports' tabs, in the bar's order; the first, the default, stays out of the address. */
public enum ReportTab implements Coded {

    /** The sales by day, method and seller. */
    SALES("sales"),

    /** The units, and the map by state. */
    UNITS("units"),

    /** The services done. */
    SERVICES("services"),

    /** The visited pets by species and breed. */
    PETS("pets"),

    /** The revenue over the catalog. */
    CATALOG("catalog"),

    /** The top products in the top categories. */
    TOP("top"),

    /** The stock's value over the catalog. */
    STOCK("stock"),

    /** How the customers came. */
    REFERRALS("referrals"),

    /** What sells with a product. */
    BASKET("basket");

    private final String code;

    ReportTab(String code) {
        this.code = code;
    }

    @Override
    public String code() {
        return this.code;
    }
}
