package br.com.wdc.petshop.api.impl.customer;

import java.text.Collator;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.customer.CustomerPetQuery;
import br.com.wdc.petshop.api.customer.CustomerPetQuery.CustomerPet;
import br.com.wdc.petshop.api.customer.CustomerStructs;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.domain.AnimalSize;
import br.com.wdc.petshop.domain.breed.Breed;
import br.com.wdc.petshop.domain.customer.CustomerCriteria;
import br.com.wdc.petshop.domain.customer.CustomerRepository;
import br.com.wdc.petshop.domain.pet.Pet;
import br.com.wdc.petshop.domain.pet.PetCriteria;
import br.com.wdc.petshop.domain.pet.PetRepository;
import br.com.wdc.petshop.domain.pet.PetSex;
import br.com.wdc.petshop.domain.species.Species;

/** A customer's pets, by name in the request's language. */
public final class CustomerPetQueryImpl implements ApiImpl<CustomerPetQuery, List<CustomerPet>> {

    @Override
    public List<CustomerPet> run(CustomerPetQuery action, ApiContext context) {
        context.requireUser();
        var ambient = PetshopAmbients.of(context);
        var customerId = action.customerId();
        if (customerId == null || CustomerRepository.BEAN.get()
                .with(ambient)
                .count(new CustomerCriteria().withCustomerId(customerId)) == 0) {
            throw new ApiException(CustomerStructs.Error.CUSTOMER_NOT_FOUND);
        }
        var pv = ProjectionValues.INSTANCE;
        var collator = Collator.getInstance(Locale.forLanguageTag(context.language()));
        collator.setStrength(Collator.PRIMARY);
        return PetRepository.BEAN.get()
                .with(ambient)
                .fetch(new PetCriteria().withCustomerId(customerId)
                        .withProjection(new Pet()
                                .withId(pv.i64)
                                .withName(pv.str)
                                .withSpecies(new Species().withId(pv.str)
                                        .withName(pv.str))
                                .withBreed(new Breed().withId(pv.i64)
                                        .withName(pv.str))
                                .withSex(PetSex.M)
                                .withSize(AnimalSize.M)
                                .withBirth(LocalDate.MIN)
                                .withNeutered(pv.bool)), 0, 1000)
                .stream()
                .sorted(Comparator.comparing(Pet::name, collator)
                        .thenComparing(Pet::id))
                .map(pet -> new CustomerPet(pet.id(), pet.name(), pet.species()
                        .id(),
                        pet.species()
                                .name(),
                        pet.breed() == null ? "" : pet.breed()
                                .name(),
                        pet.sex()
                                .name(),
                        pet.size()
                                .name(),
                        pet.birth() == null ? null : pet.birth()
                                .toString(),
                        pet.neutered()))
                .toList();
    }
}
