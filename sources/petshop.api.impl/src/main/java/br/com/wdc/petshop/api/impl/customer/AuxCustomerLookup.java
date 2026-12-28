package br.com.wdc.petshop.api.impl.customer;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.petshop.api.customer.CustomerStructs;
import br.com.wdc.petshop.api.customer.CustomerStructs.CustomerRow;
import br.com.wdc.petshop.domain.PetshopAmbient;
import br.com.wdc.petshop.domain.customer.CustomerRepository;

/** Finds a customer, in the request's ambient; {@code CUSTOMER_NOT_FOUND} when there is none. */
final class AuxCustomerLookup {

    private final CustomerRepository customers;

    AuxCustomerLookup(PetshopAmbient ambient) {
        this.customers = CustomerRepository.BEAN.get()
                .with(ambient);
    }

    /** The row of {@code customerId}; fails as not found when there is no such customer. */
    CustomerRow row(Long customerId) {
        var customer = customerId == null ? null : this.customers.fetchById(customerId, AuxCustomerRows.projection());
        if (customer == null) {
            throw new ApiException(CustomerStructs.Error.CUSTOMER_NOT_FOUND);
        }
        return AuxCustomerRows.rowOf(customer);
    }
}
