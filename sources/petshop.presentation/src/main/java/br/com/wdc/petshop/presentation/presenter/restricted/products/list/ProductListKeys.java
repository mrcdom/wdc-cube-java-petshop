package br.com.wdc.petshop.presentation.presenter.restricted.products.list;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.products.ProductsKeys;

/** The products' list: its state is the section's ({@link ProductsKeys}); it offers itself to the import over it. */
public class ProductListKeys extends ProductsKeys {

    public static final String PREFIX = "pa";

    public static final CubePlace PLACE = ProductsKeys.PLACE.child("products-list", ProductListPresenter::new);

    private static final class A {
        /** The list, which the import tells of a change. */
        static final String OWNER = PREFIX + "-owner";
    }

    public ProductListKeys(PetshopApplication app) {
        this(app, null);
    }

    public ProductListKeys(PetshopApplication app, CubeIntent intent) {
        super(app, intent, PLACE);
    }

    protected ProductListKeys(PetshopApplication app, CubeIntent intent, CubePlace place) {
        super(app, intent, place);
    }

    /** The list a dialog over it serves, while it is on the path: told when the products change. */
    public ProductListPresenter owner() {
        return (ProductListPresenter) intent().getAttribute(A.OWNER);
    }

    public ProductListKeys withOwner(ProductListPresenter owner) {
        intent().setAttribute(A.OWNER, owner);
        return this;
    }
}
