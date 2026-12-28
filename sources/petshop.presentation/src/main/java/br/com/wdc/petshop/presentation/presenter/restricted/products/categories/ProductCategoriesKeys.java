package br.com.wdc.petshop.presentation.presenter.restricted.products.categories;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.products.ProductsKeys;

/** The category model's editor: the category in focus (none: the top level). */
public class ProductCategoriesKeys extends ProductsKeys {

    public static final String PREFIX = "pc";

    public static final CubePlace PLACE = ProductsKeys.PLACE.child("products-categories",
            ProductCategoriesPresenter::new);

    private static final class P {
        static final String FOCUS = PREFIX + "-focus";
    }

    public ProductCategoriesKeys(PetshopApplication app) {
        this(app, null);
    }

    public ProductCategoriesKeys(PetshopApplication app, CubeIntent intent) {
        super(app, intent, PLACE);
    }

    /** A positive category id; {@code null}: none in focus. */
    public Long focus() {
        var id = intent().getParameterAsLong(P.FOCUS, null);
        return id != null && id > 0 ? id : null;
    }

    public ProductCategoriesKeys withFocus(Long focus) {
        intent().setParameter(P.FOCUS, focus);
        return this;
    }
}
