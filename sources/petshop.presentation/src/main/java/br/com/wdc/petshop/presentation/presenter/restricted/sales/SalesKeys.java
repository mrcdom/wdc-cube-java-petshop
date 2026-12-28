package br.com.wdc.petshop.presentation.presenter.restricted.sales;

import java.util.ArrayList;
import java.util.List;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.api.sale.SaleStructs;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.component.periodpicker.Period;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedKeys;

/**
 * The section {@code sales}: the list of the unit's sales, its period, seller, method, page and order, and the
 * sales themselves, the owner the sale's dialog tells of a change.
 */
public class SalesKeys extends RestrictedKeys {

    public static final String PREFIX = "vd";

    public static final CubePlace PLACE = RestrictedKeys.PLACE.child("sales", SalesPresenter::new);

    /** The period when the address carries none: stays out of it. */
    public static final Period DEFAULT_PERIOD = Period.DAYS7;

    /** The fields the list sorts by (the actions' own). */
    public static final List<String> SORT_FIELDS = List.of("id", "at", "customerName", "sellerName", "itemCount",
            "status", "total");

    /** The most terms an order takes. */
    public static final int MAX_SORT_TERMS = 2;

    /** The order when none is asked: the most recent first. */
    public static final List<String> DEFAULT_SORT = List.of("at:desc");

    private static final class P {
        static final String PERIOD = PREFIX + "-period";
        static final String SELLER = PREFIX + "-seller";
        static final String METHOD = PREFIX + "-method";
        static final String PAGE = PREFIX + "-page";
        static final String SORT = PREFIX + "-sort";
    }

    private static final class A {
        /** The sales, the owner the sale's dialog tells of a change. */
        static final String OWNER = PREFIX + "-owner";
    }

    public SalesKeys(PetshopApplication app) {
        this(app, null);
    }

    public SalesKeys(PetshopApplication app, CubeIntent intent) {
        super(app, intent, PLACE);
    }

    protected SalesKeys(PetshopApplication app, CubeIntent intent, CubePlace place) {
        super(app, intent, place);
    }

    public Period period() {
        var period = Period.of(intent().getParameterAsString(P.PERIOD, null));
        return period == null ? DEFAULT_PERIOD : period;
    }

    public SalesKeys withPeriod(Period period) {
        intent().setParameter(P.PERIOD, period == null || period == DEFAULT_PERIOD ? null : period.code());
        return this;
    }

    /** A positive user id; {@code null}: every seller. */
    public Long seller() {
        var id = intent().getParameterAsLong(P.SELLER, null);
        return id != null && id > 0 ? id : null;
    }

    public SalesKeys withSeller(Long seller) {
        intent().setParameter(P.SELLER, seller);
        return this;
    }

    /** One of the payment methods; {@code null}: every one. */
    public String method() {
        return methodOf(intent().getParameterAsString(P.METHOD, null));
    }

    public SalesKeys withMethod(String method) {
        intent().setParameter(P.METHOD, method);
        return this;
    }

    /** The page, from 1; the first stays out of the address. */
    public int page() {
        var page = intent().getParameterAsInteger(P.PAGE, null);
        return page != null && page > 1 && page <= 100_000 ? page : 1;
    }

    public SalesKeys withPage(int page) {
        intent().setParameter(P.PAGE, page > 1 ? Integer.valueOf(page) : null);
        return this;
    }

    /** The order: terms {@code field:asc} or {@code field:desc} of {@link #SORT_FIELDS}; empty: the default. */
    public List<String> sort() {
        return sortOf(intent().getParameterAsString(P.SORT, null));
    }

    public SalesKeys withSort(List<String> sort) {
        intent().setParameter(P.SORT, sort == null || sort.isEmpty() ? null : String.join(",", sort));
        return this;
    }

    /** The sales, owner of the dialog below them, while they are on the path. */
    public SalesPresenter owner() {
        return (SalesPresenter) intent().getAttribute(A.OWNER);
    }

    public SalesKeys withOwner(SalesPresenter owner) {
        intent().setAttribute(A.OWNER, owner);
        return this;
    }

    /** A method's code when it is one of {@link SaleStructs#METHODS}; {@code null} otherwise. */
    public static String methodOf(String text) {
        return text != null && SaleStructs.METHODS.contains(text) ? text : null;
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
