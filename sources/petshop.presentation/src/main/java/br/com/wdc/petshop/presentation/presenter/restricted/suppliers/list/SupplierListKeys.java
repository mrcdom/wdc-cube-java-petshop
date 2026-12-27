package br.com.wdc.petshop.presentation.presenter.restricted.suppliers.list;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.suppliers.SuppliersKeys;

/** The suppliers' list: its state is the section's ({@link SuppliersKeys}). */
public class SupplierListKeys extends SuppliersKeys {

    public static final String PREFIX = "fl";

    public static final CubePlace PLACE = SuppliersKeys.PLACE.child("suppliers-list", SupplierListPresenter::new);

    public SupplierListKeys(PetshopApplication app) {
        this(app, null);
    }

    public SupplierListKeys(PetshopApplication app, CubeIntent intent) {
        super(app, intent, PLACE);
    }
}
