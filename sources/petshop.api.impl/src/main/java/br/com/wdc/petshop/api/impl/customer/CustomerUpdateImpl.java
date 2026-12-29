package br.com.wdc.petshop.api.impl.customer;

import static br.com.wdc.framework.domain.projection.ProjectionValues.PV;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.petshop.api.customer.CustomerStructs;
import br.com.wdc.petshop.api.customer.CustomerStructs.CustomerRow;
import br.com.wdc.petshop.api.customer.CustomerUpdate;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.domain.customer.Customer;
import br.com.wdc.petshop.domain.customer.CustomerPhone;
import br.com.wdc.petshop.domain.unit.Unit;

/** Changes a customer's registration: the fields that changed are written, the phones only when they did. */
public final class CustomerUpdateImpl implements ApiCall<CustomerUpdate, CustomerRow> {

    private final ApiContext context;

    private final Repos repos;

    CustomerUpdateImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public CustomerRow run(CustomerUpdate action) {
        this.context.requireRole(CustomerUpdate.ROLES);
        var customers = this.repos.customers();
        var projection = registration();
        var current = customers.fetchById(action.customerId(), projection);
        if (current == null) {
            throw new ApiException(CustomerStructs.Error.CUSTOMER_NOT_FOUND);
        }
        var changed = new AuxCustomerFieldsReader(this.context).read(action.fields(),
                new Customer().withId(current.id()),
                current.unit()
                        .id());
        customers.update(changed, current, projection);
        return new AuxCustomerLookup(this.repos).row(current.id());
    }

    /** What a registration writes, as an update compares it. */
    private static Customer registration() {
        return new Customer()
                .withId(PV.i64)
                .withName(PV.str)
                .withCpf(PV.str)
                .withPhones(PV.singletonList(new CustomerPhone().withPhone(PV.str), null))
                .withEmail(PV.str)
                .withCep(PV.str)
                .withAddress(PV.str)
                .withReferredBy(new Customer().withId(PV.i64))
                .withMarketing(PV.bool)
                .withUnit(new Unit().withId(PV.i64));
    }
}
