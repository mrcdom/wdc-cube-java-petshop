package br.com.wdc.petshop.presentation.presenter.restricted.settings;

import java.util.List;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedKeys;

/** The section {@code settings}: the section on show, and the screen a user's dialog tells of a change. */
public class SettingsKeys extends RestrictedKeys {

    public static final String PREFIX = "cg";

    public static final CubePlace PLACE = RestrictedKeys.PLACE.child("settings", SettingsPresenter::new);

    /** The sections, in the list's order; the first, the default, stays out of the address. */
    public static final List<String> SECTIONS = List.of("unit", "hours", "users", "appearance");

    private static final class P {
        static final String SECTION = PREFIX + "-section";
    }

    private static final class A {
        /** The settings' screen, which a user's dialog tells of a change. */
        static final String SCREEN = PREFIX + "-screen";
    }

    public SettingsKeys(PetshopApplication app) {
        this(app, null);
    }

    public SettingsKeys(PetshopApplication app, CubeIntent intent) {
        super(app, intent, PLACE);
    }

    protected SettingsKeys(PetshopApplication app, CubeIntent intent, CubePlace place) {
        super(app, intent, place);
    }

    /** One of {@link #SECTIONS}. */
    public String section() {
        var section = intent().getParameterAsString(P.SECTION, null);
        return section != null && SECTIONS.contains(section) ? section : SECTIONS.get(0);
    }

    public SettingsKeys withSection(String section) {
        intent().setParameter(P.SECTION, section != null && SECTIONS.contains(section) && !SECTIONS.get(0)
                .equals(section) ? section : null);
        return this;
    }

    public SettingsPresenter screen() {
        return (SettingsPresenter) intent().getAttribute(A.SCREEN);
    }

    public SettingsKeys withScreen(SettingsPresenter screen) {
        intent().setAttribute(A.SCREEN, screen);
        return this;
    }
}
