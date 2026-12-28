package br.com.wdc.petshop.presentation.presenter.restricted.reports;

import br.com.wdc.petshop.presentation.Coded;

/** What the sellers' chart measures; the first, the default, stays out of the address. */
public enum SalesMetric implements Coded {

    /** The revenue. */
    REVENUE("revenue"),

    /** The number of sales. */
    SALES("sales");

    private final String code;

    SalesMetric(String code) {
        this.code = code;
    }

    @Override
    public String code() {
        return this.code;
    }
}
