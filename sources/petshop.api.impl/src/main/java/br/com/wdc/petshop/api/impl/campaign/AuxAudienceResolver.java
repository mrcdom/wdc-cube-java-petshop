package br.com.wdc.petshop.api.impl.campaign;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;

import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.campaign.CampaignStructs;
import br.com.wdc.petshop.api.impl.Blocks;
import br.com.wdc.petshop.domain.PetshopAmbient;
import br.com.wdc.petshop.domain.customer.Customer;
import br.com.wdc.petshop.domain.customer.CustomerCriteria;
import br.com.wdc.petshop.domain.customer.CustomerRepository;
import br.com.wdc.petshop.domain.customer.CustomerSituation;
import br.com.wdc.petshop.domain.pet.Pet;
import br.com.wdc.petshop.domain.pet.PetCriteria;
import br.com.wdc.petshop.domain.pet.PetRepository;

/**
 * A campaign's audience: its text ({@code species=dog;unit=1;situation=ACTIVE;marketing=1}) read, and the customers it
 * reaches, in the request's ambient.
 */
final class AuxAudienceResolver {

    /** The longest audience a campaign keeps. */
    static final int MAX_FILTER = 200;

    private final CustomerRepository customers;

    private final PetRepository pets;

    AuxAudienceResolver(PetshopAmbient ambient) {
        this.customers = CustomerRepository.BEAN.get()
                .with(ambient);
        this.pets = PetRepository.BEAN.get()
                .with(ambient);
    }

    /** An audience, read: unknown keys and values left out. */
    record Audience(String species, Long unitId, boolean marketing, CustomerSituation situation) {

        static Audience of(String filter) {
            String species = null;
            Long unitId = null;
            var marketing = false;
            CustomerSituation situation = null;
            for (var part : (filter == null ? "" : filter).split(";")) {
                var pair = part.split("=", 2);
                if (pair.length < 2 || pair[1].isBlank()) {
                    continue;
                }
                var key = pair[0].trim();
                var value = pair[1].trim();
                switch (key) {
                case "species" -> species = CampaignStructs.SPECIES.contains(value) ? value : species;
                case "unit" -> unitId = value.matches("\\d{1,6}") ? Long.valueOf(value) : unitId;
                case "marketing" -> marketing = "1".equals(value);
                case "situation" -> {
                    var upper = value.toUpperCase(Locale.ROOT);
                    situation = CampaignStructs.SITUATIONS.contains(upper) ? CustomerSituation.valueOf(upper)
                            : situation;
                }
                default -> {
                }
                }
            }
            return new Audience(species, unitId, marketing, situation);
        }
    }

    /** The keys of the customers the audience reaches, by key. */
    List<Long> customersOf(String filter) {
        var audience = Audience.of(filter);
        var pv = ProjectionValues.INSTANCE;
        var criteria = new CustomerCriteria().withUnitId(audience.unitId())
                .withSituation(audience.situation());
        if (audience.marketing()) {
            criteria.withMarketing(true);
        }
        var ids = Blocks.all((offset, limit) -> this.customers.fetch(criteria.withProjection(new Customer().withId(
                pv.i64)), offset, limit))
                .stream()
                .map(Customer::id)
                .toList();
        if (audience.species() == null) {
            return ids;
        }
        var owners = new HashSet<Long>();
        Blocks.all((offset, limit) -> this.pets.fetch(new PetCriteria().withSpeciesId(audience.species())
                .withProjection(new Pet().withId(pv.i64)
                        .withCustomer(new Customer().withId(pv.i64))),
                offset, limit))
                .forEach(pet -> owners.add(pet.customer()
                        .id()));
        return ids.stream()
                .filter(owners::contains)
                .toList();
    }
}
