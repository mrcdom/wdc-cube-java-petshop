package br.com.wdc.petshop.presentation.presenter.restricted.sales;

import java.util.List;

import br.com.wdc.framework.commons.lang.SortTerm;
import br.com.wdc.petshop.api.sale.SaleStructs.PaymentMethod;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleSort;
import br.com.wdc.petshop.presentation.component.periodpicker.Period;

/**
 * What the sales' list shows: the period, the seller, the method, the page (from 1) and the order.
 *
 * @param seller {@code null}: every one
 * @param method {@code null}: every one
 * @param sort   empty: the default
 */
public record SalesWhere(Period period, Long seller, PaymentMethod method, int page, List<SortTerm<SaleSort>> sort) {

    /** The same filters and order, on another page. */
    public SalesWhere onPage(int page) {
        return new SalesWhere(this.period, this.seller, this.method, page, this.sort);
    }
}
