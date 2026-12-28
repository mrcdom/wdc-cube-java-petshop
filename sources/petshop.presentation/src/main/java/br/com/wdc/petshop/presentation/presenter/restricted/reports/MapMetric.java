package br.com.wdc.petshop.presentation.presenter.restricted.reports;

import br.com.wdc.petshop.presentation.Coded;

/** What the map measures; the first, the default, stays out of the address. */
public enum MapMetric implements Coded {

    /** The revenue. */
    REVENUE("revenue"),

    /** The customers. */
    CUSTOMERS("customers");

    private final String code;

    MapMetric(String code) {
        this.code = code;
    }

    @Override
    public String code() {
        return this.code;
    }
}
