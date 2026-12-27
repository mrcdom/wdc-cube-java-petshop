package br.com.wdc.petshop.api.impl.pet;

import java.util.List;

import br.com.wdc.petshop.api.pet.PetStructs.VaccineRow;
import br.com.wdc.petshop.domain.vaccine.Vaccine;
import br.com.wdc.petshop.domain.vaccine.VaccineCriteria;
import br.com.wdc.petshop.domain.vaccine.VaccineRepository;

/** A pet's vaccines as the actions answer them. */
final class VaccineRows {

    /** The most vaccines a pet has. */
    static final int MOST = 500;

    private VaccineRows() {
    }

    /** The pet's vaccines, the most recent first. */
    static List<VaccineRow> of(VaccineRepository vaccines, long petId) {
        return vaccines.fetch(new VaccineCriteria().withPetId(petId)
                .withOrderBy(VaccineCriteria.OrderBy.MOST_RECENT_FIRST), 0, MOST)
                .stream()
                .map(VaccineRows::rowOf)
                .toList();
    }

    static VaccineRow rowOf(Vaccine vaccine) {
        return new VaccineRow(vaccine.id(), vaccine.pet() == null ? null : vaccine.pet()
                .id(), vaccine.name() == null ? "" : vaccine.name(), vaccine.date() == null ? "" : vaccine.date()
                        .toString(),
                vaccine.batch() == null ? "" : vaccine.batch(), vaccine.next() == null ? null : vaccine.next()
                        .toString());
    }
}
