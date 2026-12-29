package br.com.wdc.petshop.api.impl.pet;

import java.util.List;

import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.pet.PetStructs.VaccineRow;
import br.com.wdc.petshop.domain.vaccine.VaccineCriteria;
import br.com.wdc.petshop.domain.vaccine.VaccineRepository;

/** A pet's vaccines, in the request's ambient. */
final class AuxVaccineLookup {

    private final VaccineRepository vaccines;

    AuxVaccineLookup(Repos repos) {
        this.vaccines = repos.vaccines();
    }

    /** The pet's vaccines, the most recent first. */
    List<VaccineRow> rowsOf(long petId) {
        return this.vaccines.fetch(new VaccineCriteria()
                .withPetId(petId)
                .withOrderBy(VaccineCriteria.OrderBy.MOST_RECENT_FIRST), 0, AuxVaccineRows.MOST)
                .stream()
                .map(AuxVaccineRows::rowOf)
                .toList();
    }
}
