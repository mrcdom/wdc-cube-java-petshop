package br.com.wdc.petshop.api.impl.customer;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.petshop.api.customer.CustomerGet;
import br.com.wdc.petshop.api.customer.CustomerStructs.CustomerRow;
import br.com.wdc.petshop.api.impl.Repos;

/** A customer's row, for any member of the staff; not found when there is no such customer. */
public final class CustomerGetImpl implements ApiCall<CustomerGet, CustomerRow> {

    private final ApiContext context;

    private final Repos repos;

    CustomerGetImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public CustomerRow run(CustomerGet action) {
        this.context.requireUser();
        return new AuxCustomerLookup(this.repos).row(action.customerId());
    }
}
