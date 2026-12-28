package br.com.wdc.petshop.presentation.presenter.restricted.stock;

import java.util.ArrayList;
import java.util.List;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedKeys;

/**
 * The section {@code stock}: the unit's stock grouped or not, its alerts alone, its search, page and order, and the
 * stock itself, the owner its dialogs tell of a change.
 */
public class StockKeys extends RestrictedKeys {

    public static final String PREFIX = "es";

    public static final CubePlace PLACE = RestrictedKeys.PLACE.child("stock", StockPresenter::new);

    /** The groupings: by the products' category or supplier. */
    public static final List<String> GROUPINGS = List.of("category", "supplier");

    /** The fields the list sorts by. */
    public static final List<String> SORT_FIELDS = List.of("sku", "productName", "categoryName", "supplierName",
            "quantity", "minimum", "shortage", "status", "cost", "value", "batch", "expires");

    /** The most terms an order takes. */
    public static final int MAX_SORT_TERMS = 2;

    /** The order when none is asked: by the product's name. */
    public static final List<String> DEFAULT_SORT = List.of("productName:asc");

    /** The longest search. */
    public static final int MAX_SEARCH = 80;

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

    /** One of {@link #GROUPINGS}; {@code null}: a flat list. */
    public String group() {
        return groupOf(intent().getParameterAsString(P.GROUP, null));
    }

    public StockKeys withGroup(String group) {
        intent().setParameter(P.GROUP, groupOf(group));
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
        var page = intent().getParameterAsInteger(P.PAGE, null);
        return page != null && page > 1 && page <= 100_000 ? page : 1;
    }

    public StockKeys withPage(int page) {
        intent().setParameter(P.PAGE, page > 1 ? Integer.valueOf(page) : null);
        return this;
    }

    /** The order: terms {@code field:asc} or {@code field:desc} of {@link #SORT_FIELDS}; empty: the default. */
    public List<String> sort() {
        return sortOf(intent().getParameterAsString(P.SORT, null));
    }

    public StockKeys withSort(List<String> sort) {
        intent().setParameter(P.SORT, sort == null || sort.isEmpty() ? null : String.join(",", sort));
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

    public static String groupOf(String text) {
        return text != null && GROUPINGS.contains(text) ? text : null;
    }

    public static String searchOf(String text) {
        var search = text == null ? "" : text.strip();
        return search.length() > MAX_SEARCH ? search.substring(0, MAX_SEARCH) : search;
    }

    /**
     * The terms of an order's text, the unknown ones dropped, at most {@link #MAX_SORT_TERMS}; the default order is
     * empty (out of the address).
     */
    public static List<String> sortOf(String text) {
        var terms = new ArrayList<String>();
        if (text != null) {
            for (var term : text.split(",")) {
                var parts = term.trim()
                        .split(":", -1);
                if (parts.length == 2 && SORT_FIELDS.contains(parts[0]) && (parts[1].equals("asc") || parts[1]
                        .equals("desc")) && terms.size() < MAX_SORT_TERMS) {
                    terms.add(parts[0] + ":" + parts[1]);
                }
            }
        }
        return terms.equals(DEFAULT_SORT) ? List.of() : List.copyOf(terms);
    }
}
