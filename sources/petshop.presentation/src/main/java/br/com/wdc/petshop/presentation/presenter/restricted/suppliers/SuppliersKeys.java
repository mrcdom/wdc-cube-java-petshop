package br.com.wdc.petshop.presentation.presenter.restricted.suppliers;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedKeys;

/**
 * The section {@code suppliers}: the owner of the list's state (the search and the page), which the list reads and
 * hands back to it ({@link SuppliersPresenter}).
 */
public class SuppliersKeys extends RestrictedKeys {

    public static final String PREFIX = "fo";

    public static final CubePlace PLACE = RestrictedKeys.PLACE.child("suppliers", SuppliersPresenter::new);

    /** The longest search. */
    public static final int MAX_SEARCH = 80;

    private static final class P {
        static final String SEARCH = PREFIX + "-q";
        static final String PAGE = PREFIX + "-page";
    }

    private static final class A {
        /** The section, which the list finds here. */
        static final String CONCEPT = PREFIX + "-concept";
    }

    public SuppliersKeys(PetshopApplication app) {
        this(app, null);
    }

    public SuppliersKeys(PetshopApplication app, CubeIntent intent) {
        super(app, intent, PLACE);
    }

    protected SuppliersKeys(PetshopApplication app, CubeIntent intent, CubePlace place) {
        super(app, intent, place);
    }

    /** The search, trimmed, up to {@link #MAX_SEARCH} letters; {@code null} for none. */
    public String search() {
        return searchOf(intent().getParameterAsString(P.SEARCH, null));
    }

    public SuppliersKeys withSearch(String search) {
        intent().setParameter(P.SEARCH, search == null || search.isBlank() ? null : search);
        return this;
    }

    /** The page, from 1; the first stays out of the address. */
    public int page() {
        var page = intent().getParameterAsInteger(P.PAGE, null);
        return page != null && page > 1 && page <= 100_000 ? page : 1;
    }

    public SuppliersKeys withPage(int page) {
        intent().setParameter(P.PAGE, page > 1 ? Integer.valueOf(page) : null);
        return this;
    }

    /** The section, which its list reads and hands its state back to. */
    public SuppliersPresenter concept() {
        return (SuppliersPresenter) intent().getAttribute(A.CONCEPT);
    }

    public SuppliersKeys withConcept(SuppliersPresenter concept) {
        intent().setAttribute(A.CONCEPT, concept);
        return this;
    }

    /** A search as typed: trimmed, up to {@link #MAX_SEARCH} letters; {@code null} for none. */
    public static String searchOf(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        var trimmed = text.trim();
        return trimmed.length() > MAX_SEARCH ? trimmed.substring(0, MAX_SEARCH) : trimmed;
    }
}
