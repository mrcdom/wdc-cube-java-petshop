package br.com.wdc.petshop.presentation.presenter.restricted.products.detail;

import br.com.wdc.petshop.presentation.Coded;

/** A product record's tabs; the first, the default, stays out of the address. */
public enum ProductDetailTab implements Coded {

    /** The product. */
    DATA("data"),

    /** Its stock at each unit. */
    STOCK("stock");

    private final String code;

    ProductDetailTab(String code) {
        this.code = code;
    }

    @Override
    public String code() {
        return this.code;
    }
}
