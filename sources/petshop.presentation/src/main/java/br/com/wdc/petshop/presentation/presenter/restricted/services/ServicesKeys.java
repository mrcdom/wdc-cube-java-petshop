package br.com.wdc.petshop.presentation.presenter.restricted.services;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.Section;
import br.com.wdc.petshop.presentation.presenter.restricted.SectionPresenter;

/** The section {@link Section#SERVICES}: its screen is still the placeholder ({@link SectionPresenter}). */
public final class ServicesKeys extends RestrictedKeys {

    public static final String PREFIX = "sv";

    public static final CubePlace PLACE = RestrictedKeys.PLACE.child("services",
            (PetshopApplication app) -> new SectionPresenter(app, Section.SERVICES));

    public ServicesKeys(PetshopApplication app) {
        this(app, null);
    }

    public ServicesKeys(PetshopApplication app, CubeIntent intent) {
        super(app, intent, PLACE);
    }
}
