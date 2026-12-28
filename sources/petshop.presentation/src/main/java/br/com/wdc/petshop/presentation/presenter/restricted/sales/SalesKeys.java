package br.com.wdc.petshop.presentation.presenter.restricted.sales;

import java.util.List;

import br.com.wdc.framework.commons.lang.SortTerm;
import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.api.sale.SaleStructs.PaymentMethod;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleSort;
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

    /** The most terms an order takes. */
    public static final int MAX_SORT_TERMS = 2;

    /** The order when none is asked: the most recent first. */
    public static final List<SortTerm<SaleSort>> DEFAULT_SORT = List.of(SortTerm.desc(SaleSort.AT));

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
        return intent().getParameterAsEnum(P.PERIOD, Period.class, DEFAULT_PERIOD);
    }

    public SalesKeys withPeriod(Period period) {
        intent().setParameter(P.PERIOD, period == DEFAULT_PERIOD ? null : period);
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
    public PaymentMethod method() {
        return intent().getParameterAsEnum(P.METHOD, PaymentMethod.class, null);
    }

    public SalesKeys withMethod(PaymentMethod method) {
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

    /** The order; empty: the default. */
    public List<SortTerm<SaleSort>> sort() {
        return sortOf(intent().getParameterAsSort(P.SORT, SaleSort.class, MAX_SORT_TERMS));
    }

    public SalesKeys withSort(List<SortTerm<SaleSort>> sort) {
        intent().setSortParameter(P.SORT, sort);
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

    /** The terms of an order, a field once, at most {@link #MAX_SORT_TERMS}; the default order is empty (out of the address). */
    public static List<SortTerm<SaleSort>> sortOf(List<SortTerm<SaleSort>> terms) {
        var kept = sortOf(terms, MAX_SORT_TERMS);
        return kept.equals(DEFAULT_SORT) ? List.of() : kept;
    }
}
