package br.com.wdc.petshop.presentation.presenter.restricted.customers;

import java.util.List;

import br.com.wdc.framework.commons.lang.SortTerm;
import br.com.wdc.petshop.api.customer.CustomerStructs.CustomerSituation;
import br.com.wdc.petshop.api.customer.CustomerStructs.CustomerSort;

/**
 * Where the list is: the search, the situation, the unit filter, the page (from 1) and the order.
 *
 * @param search    {@code null} for none
 * @param situation {@code null} for every one
 * @param unit      {@code null} for every unit
 * @param sort      the order; empty: by name
 */
public record CustomersWhere(String search, CustomerSituation situation, Long unit, int page,
        List<SortTerm<CustomerSort>> sort) {

    public CustomersWhere {
        sort = sort == null ? List.of() : List.copyOf(sort);
    }

    /** The list with no filter, on its first page, by name. */
    public static final CustomersWhere START = new CustomersWhere(null, null, null, 1, List.of());

    /** The same filters, on another page. */
    public CustomersWhere onPage(int page) {
        return new CustomersWhere(this.search, this.situation, this.unit, page, this.sort);
    }

    /** Whether a filter is on. */
    public boolean filtered() {
        return this.search != null || this.situation != null || this.unit != null;
    }
}
