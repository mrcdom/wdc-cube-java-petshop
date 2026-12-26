package br.com.wdc.petshop.presentation.presenter.account.signin;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.account.AccountKeys;

/** The sign-in: where to go once signed in, and whether the user is back because their session ended. */
public final class SignInKeys extends AccountKeys {

    public static final String PREFIX = "en";

    public static final CubePlace PLACE = AccountKeys.PLACE.child("sign-in", SignInPresenter::new);

    /** The longest address {@code next} keeps: a longer one is no address of the application's. */
    static final int NEXT_MAX_LENGTH = 2000;

    private static final class P {
        /** The address the store's guard refused, to go to once signed in. */
        static final String NEXT = PREFIX + "-next";
    }

    private static final class A {
        /** Set when the session ended without the user asking: the sign-in says why they are back. */
        static final String SESSION_EXPIRED = PREFIX + "-session-expired";
    }

    public SignInKeys(PetshopApplication app) {
        this(app, null);
    }

    public SignInKeys(PetshopApplication app, CubeIntent intent) {
        super(app, intent, PLACE);
    }

    /**
     * The address to go to once signed in: one of the application's places with its parameters
     * ({@code name?a=1&b=2}); {@code null} for none, or for what is no such address (the address is input from
     * outside).
     */
    public String next() {
        var next = intent().getParameterAsString(P.NEXT, null);
        if (next == null || next.isBlank() || next.length() > NEXT_MAX_LENGTH) {
            return null;
        }
        var name = next.contains("?") ? next.substring(0, next.indexOf('?')) : next;
        return name.matches("[a-z][a-z0-9-]*") && !name.equals(PLACE.getName()) ? next : null;
    }

    public SignInKeys withNext(String next) {
        intent().setParameter(P.NEXT, next);
        return this;
    }

    /** Whether the user is back at the sign-in because their session ended (not from the address). */
    public boolean sessionExpired() {
        return Boolean.TRUE.equals(intent().getAttribute(A.SESSION_EXPIRED));
    }

    public SignInKeys withSessionExpired(boolean expired) {
        intent().setAttribute(A.SESSION_EXPIRED, expired ? Boolean.TRUE : null);
        return this;
    }
}
