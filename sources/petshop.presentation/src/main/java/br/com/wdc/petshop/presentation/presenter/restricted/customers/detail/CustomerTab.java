package br.com.wdc.petshop.presentation.presenter.restricted.customers.detail;

import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.api.customer.CustomerStructs.CustomerRow;

/**
 * A tab of the customer's record: a child of the record, which makes it the first time it is shown, keeps it while the
 * customer stays, and hands it its part of each trip. Which tab is on show is the record's parameter, not a place; the
 * tabs have none of their own.
 */
public interface CustomerTab {

    /** What the tab draws. */
    Scope scope();

    /** The tab is shown, by a trip or a click; {@code created}: for the first time. */
    void enter(boolean created);

    /** The customer came, or changed. */
    void showCustomer(CustomerRow row);
}
