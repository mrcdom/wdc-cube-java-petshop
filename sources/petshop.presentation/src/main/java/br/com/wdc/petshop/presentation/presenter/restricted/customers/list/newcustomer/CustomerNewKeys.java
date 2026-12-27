package br.com.wdc.petshop.presentation.presenter.restricted.customers.list.newcustomer;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.list.CustomerListKeys;

/** The registration of a new customer: a dialog over the list. */
public class CustomerNewKeys extends CustomerListKeys {

    public static final String PREFIX = "cn";

    public static final CubePlace PLACE = CustomerListKeys.PLACE.child("customers-new", CustomerNewPresenter::new);

    public CustomerNewKeys(PetshopApplication app) {
        this(app, null);
    }

    public CustomerNewKeys(PetshopApplication app, CubeIntent intent) {
        super(app, intent, PLACE);
    }
}
