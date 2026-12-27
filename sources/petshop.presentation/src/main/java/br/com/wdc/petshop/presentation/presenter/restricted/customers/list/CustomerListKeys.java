package br.com.wdc.petshop.presentation.presenter.restricted.customers.list;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.CustomersKeys;

/** The customers' list: its state is the section's ({@link CustomersKeys}). */
public class CustomerListKeys extends CustomersKeys {

    public static final String PREFIX = "cq";

    public static final CubePlace PLACE = CustomersKeys.PLACE.child("customers-list", CustomerListPresenter::new);

    public CustomerListKeys(PetshopApplication app) {
        this(app, null);
    }

    public CustomerListKeys(PetshopApplication app, CubeIntent intent) {
        super(app, intent, PLACE);
    }

    protected CustomerListKeys(PetshopApplication app, CubeIntent intent, CubePlace place) {
        super(app, intent, place);
    }
}
