package br.com.wdc.petshop.api.impl.pet;

import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.domain.medicalnote.MedicalNoteCriteria;
import br.com.wdc.petshop.domain.medicalnote.MedicalNoteRepository;
import br.com.wdc.petshop.domain.pet.Pet;
import br.com.wdc.petshop.domain.pet.PetCriteria;
import br.com.wdc.petshop.domain.pet.PetRepository;
import br.com.wdc.petshop.domain.vaccine.VaccineCriteria;
import br.com.wdc.petshop.domain.vaccine.VaccineRepository;

/** Deleting a pet, with what goes along: the rule of a pet's deletion and of its customer's. */
public final class PetRemoval {

    private PetRemoval() {
    }

    /** A pet, with its vaccines and medical notes; its offspring no longer name it as a parent. */
    public static void remove(PetRepository pets, long petId) {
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
