package br.com.wdc.petshop.presentation.presenter.restricted.customers;

import java.util.List;

import br.com.wdc.framework.commons.lang.SortTerm;
import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.api.customer.CustomerStructs.CustomerSituation;
import br.com.wdc.petshop.api.customer.CustomerStructs.CustomerSort;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedKeys;

/**
 * The section {@code customers}: the owner of the list's state (the search, the situation, the unit, the page and the
 * order), which the list and the record, its children, read and hand back to it ({@link CustomersPresenter}).
 */
public class CustomersKeys extends RestrictedKeys {

    public static final String PREFIX = "cl";

    public static final CubePlace PLACE = RestrictedKeys.PLACE.child("customers", CustomersPresenter::new);

    /** The most terms an order takes. */
    public static final int MAX_SORT_TERMS = 4;

    /** The longest search. */
    public static final int MAX_SEARCH = 80;

    private static final class P {
        static final String SEARCH = PREFIX + "-q";
        static final String SITUATION = PREFIX + "-situation";
        static final String UNIT = PREFIX + "-unit";
        static final String PAGE = PREFIX + "-page";
        static final String SORT = PREFIX + "-sort";
    }

    private static final class A {
        /** The section, which the list and the record find here. */
        static final String CONCEPT = PREFIX + "-concept";
    }

    public CustomersKeys(PetshopApplication app) {
        this(app, null);
    }

    public CustomersKeys(PetshopApplication app, CubeIntent intent) {
        super(app, intent, PLACE);
    }

    protected CustomersKeys(PetshopApplication app, CubeIntent intent, CubePlace place) {
        super(app, intent, place);
    }

    /** The search, trimmed, up to {@link #MAX_SEARCH} letters; {@code null} for none. */
    public String search() {
        var text = intent().getParameterAsString(P.SEARCH, null);
        if (text == null || text.isBlank()) {
            return null;
        }
        var trimmed = text.trim();
        return trimmed.length() > MAX_SEARCH ? trimmed.substring(0, MAX_SEARCH) : trimmed;
    }

    public CustomersKeys withSearch(String search) {
        intent().setParameter(P.SEARCH, search == null || search.isBlank() ? null : search);
        return this;
    }

    /** One of {@link #SITUATIONS}; {@code null} for every one. */
    public CustomerSituation situation() {
        return intent().getParameterAsEnum(P.SITUATION, CustomerSituation.class, null);
    }

    public CustomersKeys withSituation(CustomerSituation situation) {
        intent().setParameter(P.SITUATION, situation);
        return this;
    }

    /** The list's unit filter (not the shell's unit): a positive id; {@code null} for every unit. */
    public Long unitFilter() {
        var id = intent().getParameterAsLong(P.UNIT, null);
        return id != null && id > 0 ? id : null;
    }

    public CustomersKeys withUnitFilter(Long unit) {
        intent().setParameter(P.UNIT, unit != null && unit > 0 ? unit : null);
        return this;
    }

    /** The page, from 1; the first stays out of the address. */
    public int page() {
        var page = intent().getParameterAsInteger(P.PAGE, null);
        return page != null && page > 1 && page <= 100_000 ? page : 1;
    }

    public CustomersKeys withPage(int page) {
        intent().setParameter(P.PAGE, page > 1 ? Integer.valueOf(page) : null);
        return this;
    }

    /** The order; empty: the list's own. */
    public List<SortTerm<CustomerSort>> sort() {
        return sortOf(intent().getParameterAsSort(P.SORT, CustomerSort.class, MAX_SORT_TERMS));
    }

    public CustomersKeys withSort(List<SortTerm<CustomerSort>> sort) {
        intent().setSortParameter(P.SORT, sort);
        return this;
    }

    /** The terms of an order, a field once, at most {@link #MAX_SORT_TERMS}. */
    public static List<SortTerm<CustomerSort>> sortOf(List<SortTerm<CustomerSort>> terms) {
        return sortOf(terms, MAX_SORT_TERMS);
    }

    /** The section, which its screens read and hand their state back to. */
    public CustomersPresenter concept() {
        return (CustomersPresenter) intent().getAttribute(A.CONCEPT);
    }

    public CustomersKeys withConcept(CustomersPresenter concept) {
        intent().setAttribute(A.CONCEPT, concept);
        return this;
    }
}
