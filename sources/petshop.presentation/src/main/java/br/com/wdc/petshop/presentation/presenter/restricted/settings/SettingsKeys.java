package br.com.wdc.petshop.presentation.presenter.restricted.settings;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.Section;
import br.com.wdc.petshop.presentation.presenter.restricted.SectionPresenter;

/** The section {@link Section#SETTINGS}: its screen is still the placeholder ({@link SectionPresenter}). */
public final class SettingsKeys extends RestrictedKeys {

    public static final String PREFIX = "cg";

    public static final CubePlace PLACE = RestrictedKeys.PLACE.child("settings",
            (PetshopApplication app) -> new SectionPresenter(app, Section.SETTINGS));

    public SettingsKeys(PetshopApplication app) {
        this(app, null);
    }

    public SettingsKeys(PetshopApplication app, CubeIntent intent) {
        super(app, intent, PLACE);
    }
}
