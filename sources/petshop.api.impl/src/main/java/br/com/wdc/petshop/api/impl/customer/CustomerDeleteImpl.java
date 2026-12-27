package br.com.wdc.petshop.api.impl.customer;

import java.util.List;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.customer.CustomerDelete;
import br.com.wdc.petshop.api.customer.CustomerStructs;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.domain.customer.CustomerCriteria;
import br.com.wdc.petshop.domain.customer.CustomerRepository;
import br.com.wdc.petshop.domain.medicalnote.MedicalNoteCriteria;
import br.com.wdc.petshop.domain.medicalnote.MedicalNoteRepository;
import br.com.wdc.petshop.domain.pet.Pet;
import br.com.wdc.petshop.domain.pet.PetCriteria;
import br.com.wdc.petshop.domain.pet.PetRepository;
import br.com.wdc.petshop.domain.sale.SaleCriteria;
import br.com.wdc.petshop.domain.sale.SaleRepository;
import br.com.wdc.petshop.domain.vaccine.VaccineCriteria;
import br.com.wdc.petshop.domain.vaccine.VaccineRepository;
import br.com.wdc.petshop.domain.visit.VisitCriteria;
import br.com.wdc.petshop.domain.visit.VisitRepository;

/**
 * Deletes a customer with no visit or purchase on record. Their pets go first, each with its vaccines and medical
 * notes, its offspring unlinked from it; the files stay, as in the TypeScript pet shop.
 */
public final class CustomerDeleteImpl implements ApiImpl<CustomerDelete, Void> {

    @Override
    public Void run(CustomerDelete action, ApiContext context) {
        context.requireRole(CustomerDelete.ROLES);
        var ambient = PetshopAmbients.of(context);
        var customers = CustomerRepository.BEAN.get()
                .with(ambient);
        var customerId = action.customerId();
        if (customerId == null || customers.count(new CustomerCriteria().withCustomerId(customerId)) == 0) {
            throw new ApiException(CustomerStructs.Error.CUSTOMER_NOT_FOUND);
        }
        var pets = PetRepository.BEAN.get()
                .with(ambient);
        var petIds = petIdsOf(pets, customerId);
        var visited = !petIds.isEmpty() && VisitRepository.BEAN.get()
                .with(ambient)
                .count(new VisitCriteria().petId()
                        .in(petIds)) > 0;
        var bought = SaleRepository.BEAN.get()
                .with(ambient)
                .count(new SaleCriteria().withCustomerId(customerId)) > 0;
        if (visited || bought) {
            throw new ApiException(CustomerStructs.Error.CUSTOMER_IN_USE);
        }
        for (var petId : petIds) {
            removePet(pets, petId);
        }
        customers.delete(new CustomerCriteria().withCustomerId(customerId));
        return null;
    }

    private static List<Long> petIdsOf(PetRepository pets, long customerId) {
        var pv = ProjectionValues.INSTANCE;
        return pets.fetch(new PetCriteria().withCustomerId(customerId)
                .withProjection(new Pet().withId(pv.i64)), 0, 1000)
                .stream()
                .map(Pet::id)
                .toList();
    }

    /** A pet, with its vaccines and medical notes; its offspring no longer name it as a parent. */
    private static void removePet(PetRepository pets, long petId) {
        VaccineRepository.BEAN.get()
                .delete(new VaccineCriteria().withPetId(petId));
        MedicalNoteRepository.BEAN.get()
                .delete(new MedicalNoteCriteria().withPetId(petId));
        var pv = ProjectionValues.INSTANCE;
        var parents = new Pet().withFather(new Pet().withId(pv.i64))
                .withMother(new Pet().withId(pv.i64));
        var children = pets.fetch(new PetCriteria().withAnyOf(new PetCriteria().withFatherId(petId),
                new PetCriteria().withMotherId(petId))
                .withProjection(new Pet().withId(pv.i64)
                        .withFather(new Pet().withId(pv.i64))
                        .withMother(new Pet().withId(pv.i64))), 0, 1000);
        for (var child : children) {
            var unlinked = new Pet().withId(child.id())
                    .withFather(isParent(child.father(), petId) ? null : child.father())
                    .withMother(isParent(child.mother(), petId) ? null : child.mother());
            pets.update(unlinked, child, parents);
        }
        pets.delete(new PetCriteria().withPetId(petId));
    }

    private static boolean isParent(Pet parent, long petId) {
        return parent != null && parent.id() != null && parent.id() == petId;
    }
}
