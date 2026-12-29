package br.com.wdc.petshop.presentation.presenter.restricted.stock;

import java.util.List;

import br.com.wdc.framework.commons.lang.SortTerm;
import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.api.stock.StockStructs.StockGrouping;
import br.com.wdc.petshop.api.stock.StockStructs.StockSort;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.TypedText;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedKeys;

/**
 * The section {@code stock}: the unit's stock grouped or not, its alerts alone, its search, page and order, and the
 * stock itself, the owner its dialogs tell of a change.
 */
public class StockKeys extends RestrictedKeys {

    public static final String PREFIX = "es";

    public static final CubePlace PLACE = RestrictedKeys.PLACE.child("stock", StockPresenter::new);

    /** The most terms an order takes. */
    public static final int MAX_SORT_TERMS = 2;

    /** The order when none is asked: by the product's name. */
    public static final List<SortTerm<StockSort>> DEFAULT_SORT = List.of(SortTerm.asc(StockSort.PRODUCT_NAME));

    private static final class P {
        static final String GROUP = PREFIX + "-group";
        static final String ALERTS = PREFIX + "-alerts";
        static final String SEARCH = PREFIX + "-q";
        static final String PAGE = PREFIX + "-page";
        static final String SORT = PREFIX + "-sort";
    }

    private static final class A {
        /** The stock, the owner its dialogs tell of a change. */
        static final String OWNER = PREFIX + "-owner";
    }

    public StockKeys(PetshopApplication app) {
        this(app, null);
    }

    public StockKeys(PetshopApplication app, CubeIntent intent) {
        super(app, intent, PLACE);
    }

    protected StockKeys(PetshopApplication app, CubeIntent intent, CubePlace place) {
        super(app, intent, place);
    }

    /** How the rows are grouped; {@code null}: a flat list. */
    public StockGrouping group() {
        return intent().getParameterAsEnum(P.GROUP, StockGrouping.class, null);
    }

    public StockKeys withGroup(StockGrouping group) {
        intent().setParameter(P.GROUP, group);
        return this;
    }

    /** Only the products out of stock or under their minimum. */
    public boolean alerts() {
        return "1".equals(intent().getParameterAsString(P.ALERTS, null));
    }

    public StockKeys withAlerts(boolean alerts) {
        intent().setParameter(P.ALERTS, alerts ? "1" : null);
        return this;
    }

    /** What the products' SKU, name, category or supplier hold; empty: any. */
    public String search() {
        return searchOf(intent().getParameterAsString(P.SEARCH, null));
    }

    public StockKeys withSearch(String search) {
        var text = searchOf(search);
        intent().setParameter(P.SEARCH, text.isEmpty() ? null : text);
        return this;
    }

    /** The page, from 1; the first stays out of the address. */
    public int page() {
        return intent().getParameterAsPage(P.PAGE);
    }

    public StockKeys withPage(int page) {
        intent().setPageParameter(P.PAGE, page);
        return this;
    }

    /** The order; empty: the default. */
    public List<SortTerm<StockSort>> sort() {
        return sortOf(intent().getParameterAsSort(P.SORT, StockSort.class, MAX_SORT_TERMS));
    }

    public StockKeys withSort(List<SortTerm<StockSort>> sort) {
        intent().setSortParameter(P.SORT, sort);
        return this;
    }

    /** The stock, owner of the dialogs below it, while it is on the path. */
    public StockPresenter owner() {
        return (StockPresenter) intent().getAttribute(A.OWNER);
    }

    public StockKeys withOwner(StockPresenter owner) {
        intent().setAttribute(A.OWNER, owner);
        return this;
    }

    /** A search as typed or in the address ({@link TypedText#search}); empty for none. */
    public static String searchOf(String text) {
        var search = TypedText.search(text);
        return search == null ? "" : search;
    }

    /**
     * The terms of an order, a field once, at most {@link #MAX_SORT_TERMS}; the default order is empty (out of the
     * address).
     */
    public static List<SortTerm<StockSort>> sortOf(List<SortTerm<StockSort>> terms) {
        var kept = sortOf(terms, MAX_SORT_TERMS);
        return kept.equals(DEFAULT_SORT) ? List.of() : kept;
    }
}
