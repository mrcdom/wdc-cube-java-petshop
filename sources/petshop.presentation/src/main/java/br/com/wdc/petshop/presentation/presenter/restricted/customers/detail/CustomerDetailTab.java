package br.com.wdc.petshop.presentation.presenter.restricted.customers.detail;

/**
 * A customer record's tabs, in the bar's order; the first, the default, stays out of the address, which writes each by
 * its name in lower camel case.
 */
public enum CustomerDetailTab {

    /** The customer. */
    DATA,

    /** Their pets. */
    PETS,

    /** Their visits and purchases. */
    HISTORY;
}
