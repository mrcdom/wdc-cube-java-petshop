package br.com.wdc.petshop.presentation.presenter.restricted.schedule;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.Section;
import br.com.wdc.petshop.presentation.presenter.restricted.SectionPresenter;

/** The section {@link Section#SCHEDULE}: its screen is still the placeholder ({@link SectionPresenter}). */
public final class ScheduleKeys extends RestrictedKeys {

    public static final String PREFIX = "ag";

    public static final CubePlace PLACE = RestrictedKeys.PLACE.child("schedule",
            (PetshopApplication app) -> new SectionPresenter(app, Section.SCHEDULE));

    public ScheduleKeys(PetshopApplication app) {
        this(app, null);
    }

    public ScheduleKeys(PetshopApplication app, CubeIntent intent) {
        super(app, intent, PLACE);
    }
}
