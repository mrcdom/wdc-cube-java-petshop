package br.com.wdc.petshop.presentation.presenter.restricted.dashboard;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.Section;
import br.com.wdc.petshop.presentation.presenter.restricted.SectionPresenter;

/** The section {@link Section#DASHBOARD}: its screen is still the placeholder ({@link SectionPresenter}). */
public final class DashboardKeys extends RestrictedKeys {

    public static final String PREFIX = "pn";

    public static final CubePlace PLACE = RestrictedKeys.PLACE.child("dashboard",
            (PetshopApplication app) -> new SectionPresenter(app, Section.DASHBOARD));

    public DashboardKeys(PetshopApplication app) {
        this(app, null);
    }

    public DashboardKeys(PetshopApplication app, CubeIntent intent) {
        super(app, intent, PLACE);
    }
}
