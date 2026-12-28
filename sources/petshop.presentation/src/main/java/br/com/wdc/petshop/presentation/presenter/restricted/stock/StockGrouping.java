package br.com.wdc.petshop.presentation.presenter.restricted.stock;

import br.com.wdc.petshop.presentation.Coded;

/** How the stock's rows are grouped; none when absent. */
public enum StockGrouping implements Coded {

    /** By category. */
    CATEGORY("category"),

    /** By supplier. */
    SUPPLIER("supplier");

    private final String code;

    StockGrouping(String code) {
        this.code = code;
    }

    @Override
    public String code() {
        return this.code;
    }
}
