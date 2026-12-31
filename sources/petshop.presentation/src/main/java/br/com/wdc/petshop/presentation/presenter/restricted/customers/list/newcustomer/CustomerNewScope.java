package br.com.wdc.petshop.presentation.presenter.restricted.customers.list.newcustomer;

import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;

/** The registration of a new customer, a dialog over the list: the customer form. */
public class CustomerNewScope extends Scope {

    public static final String CLASS_ID = "9a5d2c7e04b1";

    /** The customer form. */
    public final Prop<Scope> form = prop("form");

    /** Closes the dialog: back to the list, as it was. */
    public final Event onClose = event(1);
}
