package br.com.wdc.petshop.presentation.presenter.restricted.products;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.Section;
import br.com.wdc.petshop.presentation.presenter.restricted.SectionPresenter;

/** The section {@link Section#PRODUCTS}: its screen is still the placeholder ({@link SectionPresenter}). */
public final class ProductsKeys extends RestrictedKeys {

    public static final String PREFIX = "pr";

    public static final CubePlace PLACE = RestrictedKeys.PLACE.child("products",
            (PetshopApplication app) -> new SectionPresenter(app, Section.PRODUCTS));

    public ProductsKeys(PetshopApplication app) {
        this(app, null);
    }

    public ProductsKeys(PetshopApplication app, CubeIntent intent) {
        super(app, intent, PLACE);
    }
}
