package br.com.wdc.petshop.api.impl.pet;

import static br.com.wdc.framework.domain.projection.ProjectionValues.PV;

import br.com.wdc.petshop.api.impl.Repos;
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

    public AuxPetRemoval(Repos repos) {
        this.pets = repos.pets();
        this.vaccines = repos.vaccines();
        this.notes = repos.medicalNotes();
    }

    /** A pet, with its vaccines and medical notes; its offspring no longer name it as a parent. */
    public void remove(long petId) {
        this.vaccines.delete(new VaccineCriteria().withPetId(petId));
        this.notes.delete(new MedicalNoteCriteria().withPetId(petId));
        var parents = new Pet()
                .withFather(new Pet().withId(PV.i64))
                .withMother(new Pet().withId(PV.i64));
        var offspring = new PetCriteria()
                .withAnyOf(new PetCriteria().withFatherId(petId), new PetCriteria().withMotherId(petId))
                .withProjection(new Pet()
                        .withId(PV.i64)
                        .withFather(new Pet().withId(PV.i64))
                        .withMother(new Pet().withId(PV.i64)));
        var children = this.pets.fetch(offspring);
        for (var child : children) {
            var unlinked = new Pet()
                    .withId(child.id())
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
