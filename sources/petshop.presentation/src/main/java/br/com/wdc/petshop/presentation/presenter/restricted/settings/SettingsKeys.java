package br.com.wdc.petshop.presentation.presenter.restricted.settings;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.presentation.Coded;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedKeys;

/**
 * The section {@code settings}: the section on show, and the settings themselves, the owner a user's dialog tells
 * of a change.
 */
public class SettingsKeys extends RestrictedKeys {

    public static final String PREFIX = "cg";

    public static final CubePlace PLACE = RestrictedKeys.PLACE.child("settings", SettingsPresenter::new);

    private static final class P {
        static final String SECTION = PREFIX + "-section";
    }

    private static final class A {
        /** The settings, the owner a user's dialog tells of a change. */
        static final String OWNER = PREFIX + "-owner";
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

    /** The section on show; the first when the address names none. */
    public SettingsSection section() {
        return Coded.of(SettingsSection.class, intent().getParameterAsString(P.SECTION, null), SettingsSection.UNIT);
    }

    public SettingsKeys withSection(SettingsSection section) {
        intent().setParameter(P.SECTION, Coded.inAddress(section, SettingsSection.UNIT));
        return this;
    }

    public SettingsPresenter owner() {
        return (SettingsPresenter) intent().getAttribute(A.OWNER);
    }

    public SettingsKeys withOwner(SettingsPresenter owner) {
        intent().setAttribute(A.OWNER, owner);
        return this;
    }
}
