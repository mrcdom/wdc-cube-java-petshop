package br.com.wdc.petshop.presentation.presenter.restricted.customers.detail;

import java.util.List;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.api.customer.CustomerStructs.CustomerRow;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.CustomersKeys;

/** A customer's record: the customer and the tab on show. */
public class CustomerDetailKeys extends CustomersKeys {

    public static final String PREFIX = "cf";

    public static final CubePlace PLACE = CustomersKeys.PLACE.child("customers-detail",
            CustomerDetailPresenter::new);

    /** The record's tabs, in the bar's order: the first is the default, and stays out of the address. */
    public static final List<String> TABS = List.of("data", "pets", "history");

    private static final class P {
        static final String CUSTOMER = PREFIX + "-customer";
        static final String TAB = PREFIX + "-tab";
    }

    private static final class A {
        /** The list's row the user opened: the header shows before the customer comes. */
        static final String ROW = PREFIX + "-row";
        /** The record, for its dialogs. */
        static final String DETAIL = PREFIX + "-detail";
    }

    public CustomerDetailKeys(PetshopApplication app) {
        this(app, null);
    }

    public CustomerDetailKeys(PetshopApplication app, CubeIntent intent) {
        super(app, intent, PLACE);
    }

    protected CustomerDetailKeys(PetshopApplication app, CubeIntent intent, CubePlace place) {
        super(app, intent, place);
    }

    /** A positive customer id; {@code null} when the address carries none it can use. */
    public Long customer() {
        var id = intent().getParameterAsLong(P.CUSTOMER, null);
        return id != null && id > 0 ? id : null;
    }

    public CustomerDetailKeys withCustomer(Long customer) {
        intent().setParameter(P.CUSTOMER, customer);
        return this;
    }

    /** One of {@link #TABS}. */
    public String tab() {
        var tab = intent().getParameterAsString(P.TAB, null);
        return tab != null && TABS.contains(tab) ? tab : TABS.get(0);
    }

    public CustomerDetailKeys withTab(String tab) {
        intent().setParameter(P.TAB, tab == null || tab.equals(TABS.get(0)) ? null : tab);
        return this;
    }

    /** The list's row the user opened, when they came from it. */
    public CustomerRow row() {
        return (CustomerRow) intent().getAttribute(A.ROW);
    }

    public CustomerDetailKeys withRow(CustomerRow row) {
        intent().setAttribute(A.ROW, row);
        return this;
    }

    /** The record, for its dialogs. */
    public CustomerDetailPresenter detail() {
        return (CustomerDetailPresenter) intent().getAttribute(A.DETAIL);
    }

    public CustomerDetailKeys withDetail(CustomerDetailPresenter detail) {
        intent().setAttribute(A.DETAIL, detail);
        return this;
    }
}
