package br.com.wdc.petshop.presentation.presenter.restricted.services;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.api.service.ServiceStructs;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedKeys;

/**
 * The section {@code services}: the category the price table shows, and the services themselves, the owner its
 * dialog tells of a change.
 */
public class ServicesKeys extends RestrictedKeys {

    public static final String PREFIX = "sv";

    public static final CubePlace PLACE = RestrictedKeys.PLACE.child("services", ServicesPresenter::new);

    private static final class P {
        static final String CATEGORY = PREFIX + "-category";
    }

    private static final class A {
        /** The services, the owner the new service's dialog tells of a change. */
        static final String OWNER = PREFIX + "-owner";
    }

    public ServicesKeys(PetshopApplication app) {
        this(app, null);
    }

    public ServicesKeys(PetshopApplication app, CubeIntent intent) {
        super(app, intent, PLACE);
    }

    protected ServicesKeys(PetshopApplication app, CubeIntent intent, CubePlace place) {
        super(app, intent, place);
    }

    /** One of the services' categories ({@link ServiceStructs.ServiceRow#category}); {@code null}: every one. */
    public String category() {
        return categoryOf(intent().getParameterAsString(P.CATEGORY, null));
    }

    public ServicesKeys withCategory(String category) {
        intent().setParameter(P.CATEGORY, categoryOf(category));
        return this;
    }

    /** The services, owner of the dialog below them, while they are on the path. */
    public ServicesPresenter owner() {
        return (ServicesPresenter) intent().getAttribute(A.OWNER);
    }

    public ServicesKeys withOwner(ServicesPresenter owner) {
        intent().setAttribute(A.OWNER, owner);
        return this;
    }

    /** A category's code when it is one of the services' categories; {@code null} otherwise. */
    public static String categoryOf(String text) {
        return text != null && ServicesPresenter.CATEGORIES.contains(text) ? text : null;
    }
}
