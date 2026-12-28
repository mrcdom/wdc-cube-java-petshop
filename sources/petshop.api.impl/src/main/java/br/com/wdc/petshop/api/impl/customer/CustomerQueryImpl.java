package br.com.wdc.petshop.api.impl.customer;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.customer.CustomerQuery;
import br.com.wdc.petshop.api.customer.CustomerQuery.CustomerPage;
import br.com.wdc.petshop.api.impl.Pages;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.domain.customer.CustomerRepository;

/** A page of customers, for any member of the staff: every unit's customers are the chain's. */
public final class CustomerQueryImpl implements ApiImpl<CustomerQuery, CustomerPage> {

    @Override
    public CustomerPage run(CustomerQuery action, ApiContext context) {
        context.requireUser();
        var customers = CustomerRepository.BEAN.get()
                .with(PetshopAmbients.of(context));
        var criteria = AuxCustomerFilters
                .filters(action.search(), AuxCustomerFilters.situationOf(action.situation()), action
                        .unitId())
                .withOrderBy(AuxCustomerFilters.orderOf(action.sort()));
        var total = customers.count(criteria);
        var pages = Pages.of(action.page(), action.size(), CustomerQuery.DEFAULT_SIZE, total);
        var rows = customers.fetch(criteria.withProjection(AuxCustomerRows.projection()), pages.offset(), pages.size())
                .stream()
                .map(AuxCustomerRows::rowOf)
                .toList();
        return new CustomerPage(rows, pages.page(), pages.totalPages(), total);
    }
}
