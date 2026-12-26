package br.com.wdc.petshop.presentation.presenter.restricted.stock;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.Section;
import br.com.wdc.petshop.presentation.presenter.restricted.SectionPresenter;

/** The section {@link Section#STOCK}: its screen is still the placeholder ({@link SectionPresenter}). */
public final class StockKeys extends RestrictedKeys {

    public static final String PREFIX = "es";

    public static final CubePlace PLACE = RestrictedKeys.PLACE.child("stock",
            (PetshopApplication app) -> new SectionPresenter(app, Section.STOCK));

    public StockKeys(PetshopApplication app) {
        this(app, null);
    }

    public StockKeys(PetshopApplication app, CubeIntent intent) {
        super(app, intent, PLACE);
    }
}
