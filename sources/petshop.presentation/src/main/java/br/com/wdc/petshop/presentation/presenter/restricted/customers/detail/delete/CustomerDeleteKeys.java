package br.com.wdc.petshop.presentation.presenter.restricted.customers.detail.delete;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.detail.CustomerDetailKeys;

/** The confirmation of a customer's deletion: a dialog over the record. */
public class CustomerDeleteKeys extends CustomerDetailKeys {

    public static final String PREFIX = "ck";

    public static final CubePlace PLACE = CustomerDetailKeys.PLACE.child("customers-delete",
            CustomerDeletePresenter::new);

    public CustomerDeleteKeys(PetshopApplication app) {
        this(app, null);
    }

    public CustomerDeleteKeys(PetshopApplication app, CubeIntent intent) {
        super(app, intent, PLACE);
    }
}
