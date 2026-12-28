package br.com.wdc.petshop.presentation.presenter.restricted.products.list.importing;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.products.list.ProductListKeys;

/** The import of a spreadsheet, in a dialog over the list: no names of its own. */
public class ProductImportKeys extends ProductListKeys {

    public static final String PREFIX = "pi";

    public static final CubePlace PLACE = ProductListKeys.PLACE.child("products-import", ProductImportPresenter::new);

    public ProductImportKeys(PetshopApplication app) {
        this(app, null);
    }

    public ProductImportKeys(PetshopApplication app, CubeIntent intent) {
        super(app, intent, PLACE);
    }
}
