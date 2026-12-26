package br.com.wdc.petshop.presentation.presenter.restricted.breeds;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.Section;
import br.com.wdc.petshop.presentation.presenter.restricted.SectionPresenter;

/** The section {@link Section#BREEDS}: its screen is still the placeholder ({@link SectionPresenter}). */
public final class BreedsKeys extends RestrictedKeys {

    public static final String PREFIX = "rc";

    public static final CubePlace PLACE = RestrictedKeys.PLACE.child("breeds",
            (PetshopApplication app) -> new SectionPresenter(app, Section.BREEDS));

    public BreedsKeys(PetshopApplication app) {
        this(app, null);
    }

    public BreedsKeys(PetshopApplication app, CubeIntent intent) {
        super(app, intent, PLACE);
    }
}
