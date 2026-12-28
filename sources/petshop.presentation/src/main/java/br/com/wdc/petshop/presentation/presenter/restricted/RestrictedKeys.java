package br.com.wdc.petshop.presentation.presenter.restricted;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.RootKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.tour.TourScope;

/**
 * The store: the unit being worked in and the tour's open page. A guard place: without a session it sends to the
 * sign-in; alone, it goes on to the profile's first section. The sections inside it find the shell here
 * ({@link #shell}).
 */
public class RestrictedKeys extends RootKeys {

    public static final String PREFIX = "lj";

    public static final CubePlace PLACE = RootKeys.PLACE.child("store", RestrictedPresenter::new);

    private static final class P {
        /** The unit being worked in; absent for the user's first (their default). */
        static final String UNIT = PREFIX + "-unit";
        /** The tour's open page, from 1; absent with the tour closed. */
        static final String TOUR = PREFIX + "-tour";
    }

    private static final class A {
        /** The shell: the sections inside ask it to enter ({@code allowEntry}) and read the unit from it. */
        static final String SHELL = PREFIX + "-shell";
    }

    public RestrictedKeys(PetshopApplication app) {
        this(app, null);
    }

    public RestrictedKeys(PetshopApplication app, CubeIntent intent) {
        super(app, intent, PLACE);
    }

    protected RestrictedKeys(PetshopApplication app, CubeIntent intent, CubePlace place) {
        super(app, intent, place);
    }

    /** A positive unit id, or {@code null} when the address carries none it can use. */
    public Long unit() {
        var id = intent().getParameterAsLong(P.UNIT, null);
        return id != null && id > 0 ? id : null;
    }

    public RestrictedKeys withUnit(Long unit) {
        intent().setParameter(P.UNIT, unit != null && unit > 0 ? unit : null);
        return this;
    }

    /** The tour's page, from 1 to {@link TourScope#PAGE_COUNT}; {@code null} with the tour closed or out of range. */
    public Integer tour() {
        var page = intent().getParameterAsInteger(P.TOUR, null);
        return page != null && page >= 1 && page <= TourScope.PAGE_COUNT ? page : null;
    }

    public RestrictedKeys withTour(Integer page) {
        intent().setParameter(P.TOUR, page);
        return this;
    }

    /** The shell, which the sections inside ask to enter. */
    public RestrictedPresenter shell() {
        return (RestrictedPresenter) intent().getAttribute(A.SHELL);
    }

    public RestrictedKeys withShell(RestrictedPresenter shell) {
        intent().setAttribute(A.SHELL, shell);
        return this;
    }
}
