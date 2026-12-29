package br.com.wdc.petshop.api.impl.customer;

import java.util.Objects;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.petshop.api.customer.CustomerQuery;
import br.com.wdc.petshop.api.customer.CustomerQuery.CustomerPage;
import br.com.wdc.petshop.api.impl.Repos;

/** A page of customers, for any member of the staff: every unit's customers are the chain's. */
public final class CustomerQueryImpl implements ApiCall<CustomerQuery, CustomerPage> {

    private final ApiContext context;

    private final Repos repos;

    CustomerQueryImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public CustomerPage run(CustomerQuery action) {
        this.context.requireUser();
        var customers = this.repos.customers();
        var criteria = AuxCustomerFilters
                .filters(action.search(), AuxCustomerFilters.situationOf(action.situation()), action
                        .unitId())
                .withOrderBy(AuxCustomerFilters.orderOf(action.sort()));
        // past the last page, the last
        var asked = Objects.requireNonNullElse(action.page(), 0);
        var size = Objects.requireNonNullElse(action.size(), CustomerQuery.DEFAULT_SIZE);
        var page = customers.fetchPage(criteria.withProjection(AuxCustomerRows.projection()), asked, size);
        var rows = page.items()
                .stream()
                .map(AuxCustomerRows::rowOf)
                .toList();
        return new CustomerPage(rows, page.page(), page.totalPages(), page.totalItems());
    }
}
