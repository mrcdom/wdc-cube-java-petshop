package br.com.wdc.petshop.api.impl.pet;

import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.impl.Blocks;
import br.com.wdc.petshop.domain.PetshopAmbient;
import br.com.wdc.petshop.domain.medicalnote.MedicalNoteCriteria;
import br.com.wdc.petshop.domain.medicalnote.MedicalNoteRepository;
import br.com.wdc.petshop.domain.pet.Pet;
import br.com.wdc.petshop.domain.pet.PetCriteria;
import br.com.wdc.petshop.domain.pet.PetRepository;
import br.com.wdc.petshop.domain.vaccine.VaccineCriteria;
import br.com.wdc.petshop.domain.vaccine.VaccineRepository;

/**
 * Deleting a pet, with what goes along. Shared on purpose: a customer's deletion removes their pets by it.
 */
public final class AuxPetRemoval {

    private final PetRepository pets;

    private final VaccineRepository vaccines;

    private final MedicalNoteRepository notes;

    public AuxPetRemoval(PetshopAmbient ambient) {
        this.pets = PetRepository.BEAN.get()
                .with(ambient);
        this.vaccines = VaccineRepository.BEAN.get()
                .with(ambient);
        this.notes = MedicalNoteRepository.BEAN.get()
                .with(ambient);
    }

    /** A pet, with its vaccines and medical notes; its offspring no longer name it as a parent. */
    public void remove(long petId) {
        this.vaccines.delete(new VaccineCriteria().withPetId(petId));
        this.notes.delete(new MedicalNoteCriteria().withPetId(petId));
        var pv = ProjectionValues.INSTANCE;
        var parents = new Pet().withFather(new Pet().withId(pv.i64))
                .withMother(new Pet().withId(pv.i64));
        var offspring = new PetCriteria().withAnyOf(new PetCriteria().withFatherId(petId), new PetCriteria()
                .withMotherId(petId))
                .withProjection(new Pet().withId(pv.i64)
                        .withFather(new Pet().withId(pv.i64))
                        .withMother(new Pet().withId(pv.i64)));
        var children = Blocks.all((offset, limit) -> this.pets.fetch(offspring, offset, limit));
        for (var child : children) {
            var unlinked = new Pet().withId(child.id())
                    .withFather(isParent(child.father(), petId) ? null : child.father())
                    .withMother(isParent(child.mother(), petId) ? null : child.mother());
            this.pets.update(unlinked, child, parents);
        }
        this.pets.delete(new PetCriteria().withPetId(petId));
    }

    private static boolean isParent(Pet parent, long petId) {
        return parent != null && parent.id() != null && parent.id() == petId;
    }
}
