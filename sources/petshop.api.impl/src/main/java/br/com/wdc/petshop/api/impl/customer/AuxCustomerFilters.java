package br.com.wdc.petshop.api.impl.customer;

import java.util.List;

import br.com.wdc.framework.commons.lang.SortTerm;
import br.com.wdc.petshop.api.customer.CustomerStructs;
import br.com.wdc.petshop.api.customer.CustomerStructs.CustomerSort;
import br.com.wdc.petshop.api.impl.Codes;
import br.com.wdc.petshop.domain.customer.CustomerCriteria;
import br.com.wdc.petshop.domain.customer.CustomerSituation;

/** The customers' list as the request asks it: the words, the situation today, the unit, and the order. */
final class AuxCustomerFilters {

    private AuxCustomerFilters() {
    }

    /** The most terms an order takes. */

    /** The situation of the request; {@code null} for none; an unknown one is an invalid input. */
    static CustomerSituation situationOf(CustomerStructs.CustomerSituation situation) {
        return Codes.as(CustomerSituation.class, situation);
    }

    /** The list's filters: the words, the situation today, the unit. */
    static CustomerCriteria filters(String search, CustomerSituation situation, Long unitId) {
        return new CustomerCriteria().withSearch(search)
                .withSituation(situation)
                .withUnitId(unitId);
    }

    /** The order asked, by name when none: the contract refused a term that does not read. */
    static List<SortTerm<CustomerCriteria.Field>> orderOf(List<SortTerm<CustomerSort>> sort) {
        var order = SortTerm.as(sort, CustomerCriteria.Field.class);
        return order.isEmpty() ? List.of(SortTerm.asc(CustomerCriteria.Field.NAME)) : order;
    }
}
