package br.com.wdc.petshop.api.impl.customer;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.customer.CustomerQuery;
import br.com.wdc.petshop.api.customer.CustomerQuery.CustomerPage;
import br.com.wdc.petshop.api.customer.CustomerQuery.CustomerRow;
import br.com.wdc.petshop.api.impl.Pages;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.domain.SortTerm;
import br.com.wdc.petshop.domain.customer.Customer;
import br.com.wdc.petshop.domain.customer.CustomerCriteria;
import br.com.wdc.petshop.domain.customer.CustomerPhone;
import br.com.wdc.petshop.domain.customer.CustomerRepository;
import br.com.wdc.petshop.domain.unit.Unit;

/** A page of customers, by name, for any member of the staff: every unit's customers are the chain's. */
public final class CustomerQueryImpl implements ApiImpl<CustomerQuery, CustomerPage> {

    @Override
    public CustomerPage run(CustomerQuery action, ApiContext context) {
        context.requireUser();
        var pv = ProjectionValues.INSTANCE;
        var customers = CustomerRepository.BEAN.get()
                .with(PetshopAmbients.of(context));
        var criteria = new CustomerCriteria().withSearch(action.search())
                .withUnitId(action.unitId())
                .withOrderBy(SortTerm.asc(CustomerCriteria.Field.NAME));
        var total = customers.count(criteria);
        var pages = Pages.of(action.page(), action.size(), CustomerQuery.DEFAULT_SIZE, total);
        var rows = customers.fetch(criteria.withProjection(new Customer()
                .withId(pv.i64)
                .withName(pv.str)
                .withCpf(pv.str)
                .withPhones(pv.singletonList(new CustomerPhone().withPhone(pv.str), null))
                .withUnit(new Unit().withId(pv.i64))), pages.offset(), pages.size())
                .stream()
                .map(customer -> new CustomerRow(customer.id(), customer.name(), customer.cpf(), customer.phones()
                        .stream()
                        .map(CustomerPhone::phone)
                        .toList(),
                        customer.unit()
                                .id()))
                .toList();
        return new CustomerPage(rows, pages.page(), pages.totalPages(), total);
    }
}
