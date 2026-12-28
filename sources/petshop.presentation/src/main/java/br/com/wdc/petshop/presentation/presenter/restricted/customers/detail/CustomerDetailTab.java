package br.com.wdc.petshop.presentation.presenter.restricted.customers.detail;

import br.com.wdc.petshop.presentation.Coded;

/** A customer record's tabs, in the bar's order; the first, the default, stays out of the address. */
public enum CustomerDetailTab implements Coded {

    /** The customer. */
    DATA("data"),

    /** Their pets. */
    PETS("pets"),

    /** Their visits and purchases. */
    HISTORY("history");

    private final String code;

    CustomerDetailTab(String code) {
        this.code = code;
    }

    @Override
    public String code() {
        return this.code;
    }
}
