package br.com.wdc.petshop.presentation.presenter.account.forgot;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.account.AccountKeys;

/** The recovery of a password: the login typed, brought from the sign-in. */
public final class ForgotPasswordKeys extends AccountKeys {

    public static final String PREFIX = "rs";

    public static final CubePlace PLACE = AccountKeys.PLACE.child("forgot-password", ForgotPasswordPresenter::new);

    /** The longest login the address keeps. */
    static final int LOGIN_MAX_LENGTH = 40;

    private static final class P {
        /** The login typed. */
        static final String LOGIN = PREFIX + "-login";
    }

    public ForgotPasswordKeys(PetshopApplication app) {
        this(app, null);
    }

    public ForgotPasswordKeys(PetshopApplication app, CubeIntent intent) {
        super(app, intent, PLACE);
    }

    /** The login, trimmed; {@code null} for none, or for one longer than a login can be. */
    public String login() {
        var login = intent().getParameterAsString(P.LOGIN, null);
        if (login == null) {
            return null;
        }
        login = login.trim();
        return login.isEmpty() || login.length() > LOGIN_MAX_LENGTH ? null : login;
    }

    public ForgotPasswordKeys withLogin(String login) {
        var trimmed = login == null ? "" : login.trim();
        intent().setParameter(P.LOGIN, trimmed.isEmpty() ? null : trimmed);
        return this;
    }
}
