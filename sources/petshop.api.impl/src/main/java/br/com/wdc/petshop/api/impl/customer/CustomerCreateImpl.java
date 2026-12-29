package br.com.wdc.petshop.api.impl.customer;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.customer.CustomerCreate;
import br.com.wdc.petshop.api.customer.CustomerStructs.CustomerRow;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.domain.customer.Customer;

/** Registers a customer, with a zero balance, registered now. */
public final class CustomerCreateImpl implements ApiImpl<CustomerCreate, CustomerRow> {

    @Override
    public CustomerRow run(CustomerCreate action, ApiContext context) {
        var repos = Repos.of(context);
        context.requireRole(CustomerCreate.ROLES);
        var customers = repos.customers();
        var customer = new AuxCustomerFieldsReader(context).read(action.fields(), new Customer(), null)
                .withBalance(0)
                .withCreatedAt(LocalDateTime.now(context.clock())
                        .truncatedTo(ChronoUnit.MINUTES));
        customers.insert(customer);
        return new AuxCustomerLookup(repos).row(customer.id());
    }
}
