package br.com.wdc.petshop.api.impl.customer;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.customer.CustomerCreate;
import br.com.wdc.petshop.api.customer.CustomerStructs.CustomerRow;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.domain.customer.Customer;
import br.com.wdc.petshop.domain.customer.CustomerRepository;

/** Registers a customer, with a zero balance, registered now. */
public final class CustomerCreateImpl implements ApiImpl<CustomerCreate, CustomerRow> {

    @Override
    public CustomerRow run(CustomerCreate action, ApiContext context) {
        context.requireRole(CustomerCreate.ROLES);
        var customers = CustomerRepository.BEAN.get()
                .with(PetshopAmbients.of(context));
        var customer = new AuxCustomerFieldsReader(context).read(action.fields(), new Customer(), null)
                .withBalance(0)
                .withCreatedAt(LocalDateTime.now(context.clock())
                        .truncatedTo(ChronoUnit.MINUTES));
        customers.insert(customer);
        return new AuxCustomerLookup(PetshopAmbients.of(context)).row(customer.id());
    }
}
