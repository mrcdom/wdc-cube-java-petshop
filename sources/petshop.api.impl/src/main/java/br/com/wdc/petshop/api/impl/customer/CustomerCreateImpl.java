package br.com.wdc.petshop.api.impl.customer;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.petshop.api.customer.CustomerCreate;
import br.com.wdc.petshop.api.customer.CustomerStructs.CustomerRow;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.domain.customer.Customer;

/** Registers a customer, with a zero balance, registered now. */
public final class CustomerCreateImpl implements ApiCall<CustomerCreate, CustomerRow> {

    private final ApiContext context;

    private final Repos repos;

    CustomerCreateImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public CustomerRow run(CustomerCreate action) {
        this.context.requireRole(CustomerCreate.ROLES);
        var customers = this.repos.customers();
        var customer = new AuxCustomerFieldsReader(this.context).read(action.fields(), new Customer(), null)
                .withBalance(0)
                .withCreatedAt(LocalDateTime.now(this.context.clock())
                        .truncatedTo(ChronoUnit.MINUTES));
        customers.insert(customer);
        return new AuxCustomerLookup(this.repos).row(customer.id());
    }
}
