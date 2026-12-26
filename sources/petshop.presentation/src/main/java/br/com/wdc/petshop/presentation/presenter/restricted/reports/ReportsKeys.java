package br.com.wdc.petshop.presentation.presenter.restricted.reports;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.Section;
import br.com.wdc.petshop.presentation.presenter.restricted.SectionPresenter;

/** The section {@link Section#REPORTS}: its screen is still the placeholder ({@link SectionPresenter}). */
public final class ReportsKeys extends RestrictedKeys {

    public static final String PREFIX = "re";

    public static final CubePlace PLACE = RestrictedKeys.PLACE.child("reports",
            (PetshopApplication app) -> new SectionPresenter(app, Section.REPORTS));

    public ReportsKeys(PetshopApplication app) {
        this(app, null);
    }

    public ReportsKeys(PetshopApplication app, CubeIntent intent) {
        super(app, intent, PLACE);
    }
}
