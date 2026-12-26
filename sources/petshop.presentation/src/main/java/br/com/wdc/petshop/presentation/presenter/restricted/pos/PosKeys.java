package br.com.wdc.petshop.presentation.presenter.restricted.pos;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.Section;
import br.com.wdc.petshop.presentation.presenter.restricted.SectionPresenter;

/** The section {@link Section#POS}: its screen is still the placeholder ({@link SectionPresenter}). */
public final class PosKeys extends RestrictedKeys {

    public static final String PREFIX = "pv";

    public static final CubePlace PLACE = RestrictedKeys.PLACE.child("pos",
            (PetshopApplication app) -> new SectionPresenter(app, Section.POS));

    public PosKeys(PetshopApplication app) {
        this(app, null);
    }

    public PosKeys(PetshopApplication app, CubeIntent intent) {
        super(app, intent, PLACE);
    }
}
