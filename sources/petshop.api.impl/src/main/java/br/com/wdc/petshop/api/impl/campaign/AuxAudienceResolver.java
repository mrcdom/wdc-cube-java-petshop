package br.com.wdc.petshop.api.impl.campaign;

import java.util.List;

import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.impl.Blocks;
import br.com.wdc.petshop.domain.PetshopAmbient;
import br.com.wdc.petshop.domain.campaign.CampaignAudience;
import br.com.wdc.petshop.domain.customer.Customer;
import br.com.wdc.petshop.domain.customer.CustomerRepository;

/** The customers an audience reaches, in the request's ambient (the situation is the ambient's day's). */
final class AuxAudienceResolver {

    private final CustomerRepository customers;

    AuxAudienceResolver(PetshopAmbient ambient) {
        this.customers = CustomerRepository.BEAN.get()
                .with(ambient);
    }

    /** How many customers it reaches. */
    int count(CampaignAudience audience) {
        return this.customers.count(audience.customers());
    }

    /** The keys of the customers it reaches, by key. */
    List<Long> customersOf(CampaignAudience audience) {
        var projection = new Customer().withId(ProjectionValues.INSTANCE.i64);
        return Blocks.all((offset, limit) -> this.customers.fetch(audience.customers()
                .withProjection(projection), offset, limit))
                .stream()
                .map(Customer::id)
                .toList();
    }

    /** The first {@code limit} of the customers it reaches, by key, read with {@code projection}. */
    List<Customer> first(CampaignAudience audience, Customer projection, int limit) {
        return this.customers.fetch(audience.customers()
                .withProjection(projection), 0, limit);
    }
}
