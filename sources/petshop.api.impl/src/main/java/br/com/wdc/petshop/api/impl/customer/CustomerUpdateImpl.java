package br.com.wdc.petshop.api.impl.customer;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.customer.CustomerStructs;
import br.com.wdc.petshop.api.customer.CustomerStructs.CustomerRow;
import br.com.wdc.petshop.api.customer.CustomerUpdate;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.domain.customer.Customer;
import br.com.wdc.petshop.domain.customer.CustomerPhone;
import br.com.wdc.petshop.domain.customer.CustomerRepository;
import br.com.wdc.petshop.domain.unit.Unit;

/** Changes a customer's registration: the fields that changed are written, the phones only when they did. */
public final class CustomerUpdateImpl implements ApiImpl<CustomerUpdate, CustomerRow> {

    @Override
    public CustomerRow run(CustomerUpdate action, ApiContext context) {
        context.requireRole(CustomerUpdate.ROLES);
        var customers = CustomerRepository.BEAN.get()
                .with(PetshopAmbients.of(context));
        var projection = registration();
        var current = customers.fetchById(action.customerId(), projection);
        if (current == null) {
            throw new ApiException(CustomerStructs.Error.CUSTOMER_NOT_FOUND);
        }
        var changed = new AuxCustomerFieldsReader(context).read(action.fields(), new Customer().withId(current.id()),
                current.unit()
                        .id());
        customers.update(changed, current, projection);
        return new AuxCustomerLookup(PetshopAmbients.of(context)).row(current.id());
    }

    /** What a registration writes, as an update compares it. */
    private static Customer registration() {
        var pv = ProjectionValues.INSTANCE;
        return new Customer()
                .withId(pv.i64)
                .withName(pv.str)
                .withCpf(pv.str)
                .withPhones(pv.singletonList(new CustomerPhone().withPhone(pv.str), null))
                .withEmail(pv.str)
                .withCep(pv.str)
                .withAddress(pv.str)
                .withReferredBy(new Customer().withId(pv.i64))
                .withMarketing(pv.bool)
                .withUnit(new Unit().withId(pv.i64));
    }
}
