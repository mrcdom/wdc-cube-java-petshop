package br.com.wdc.petshop.presentation.presenter.restricted.suppliers;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.Section;
import br.com.wdc.petshop.presentation.presenter.restricted.SectionPresenter;

/** The section {@link Section#SUPPLIERS}: its screen is still the placeholder ({@link SectionPresenter}). */
public final class SuppliersKeys extends RestrictedKeys {

    public static final String PREFIX = "fo";

    public static final CubePlace PLACE = RestrictedKeys.PLACE.child("suppliers",
            (PetshopApplication app) -> new SectionPresenter(app, Section.SUPPLIERS));

    public SuppliersKeys(PetshopApplication app) {
        this(app, null);
    }

    public SuppliersKeys(PetshopApplication app, CubeIntent intent) {
        super(app, intent, PLACE);
    }
}
