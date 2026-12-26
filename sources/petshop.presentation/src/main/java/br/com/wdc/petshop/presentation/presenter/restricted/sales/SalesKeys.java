package br.com.wdc.petshop.presentation.presenter.restricted.sales;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.Section;
import br.com.wdc.petshop.presentation.presenter.restricted.SectionPresenter;

/** The section {@link Section#SALES}: its screen is still the placeholder ({@link SectionPresenter}). */
public final class SalesKeys extends RestrictedKeys {

    public static final String PREFIX = "vd";

    public static final CubePlace PLACE = RestrictedKeys.PLACE.child("sales",
            (PetshopApplication app) -> new SectionPresenter(app, Section.SALES));

    public SalesKeys(PetshopApplication app) {
        this(app, null);
    }

    public SalesKeys(PetshopApplication app, CubeIntent intent) {
        super(app, intent, PLACE);
    }
}
