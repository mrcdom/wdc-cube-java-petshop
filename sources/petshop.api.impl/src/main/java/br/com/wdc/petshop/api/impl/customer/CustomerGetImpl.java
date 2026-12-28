package br.com.wdc.petshop.api.impl.customer;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.customer.CustomerGet;
import br.com.wdc.petshop.api.customer.CustomerStructs.CustomerRow;
import br.com.wdc.petshop.api.impl.PetshopAmbients;

/** A customer's row, for any member of the staff; not found when there is no such customer. */
public final class CustomerGetImpl implements ApiImpl<CustomerGet, CustomerRow> {

    @Override
    public CustomerRow run(CustomerGet action, ApiContext context) {
        context.requireUser();
        return new AuxCustomerLookup(PetshopAmbients.of(context)).row(action.customerId());
    }
}
