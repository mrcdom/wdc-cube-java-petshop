package br.com.wdc.petshop.presentation.presenter.restricted.settings.user;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.settings.SettingsKeys;

/** A user's dialog, over the settings: the user (none: a new one). The password typed never goes to the address. */
public class SettingsUserKeys extends SettingsKeys {

    public static final String PREFIX = "us";

    public static final CubePlace PLACE = SettingsKeys.PLACE.child("settings-user", SettingsUserPresenter::new);

    private static final class P {
        static final String USER = PREFIX + "-user";
    }

    public SettingsUserKeys(PetshopApplication app) {
        this(app, null);
    }

    public SettingsUserKeys(PetshopApplication app, CubeIntent intent) {
        super(app, intent, PLACE);
    }

    /** A positive user id; {@code null}: a new one. */
    public Long user() {
        var id = intent().getParameterAsLong(P.USER, null);
        return id != null && id > 0 ? id : null;
    }

    public SettingsUserKeys withUser(Long user) {
        intent().setParameter(P.USER, user != null && user > 0 ? user : null);
        return this;
    }
}
