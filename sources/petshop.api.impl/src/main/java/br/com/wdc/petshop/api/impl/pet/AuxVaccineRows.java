package br.com.wdc.petshop.api.impl.pet;

import br.com.wdc.petshop.api.pet.PetStructs.VaccineRow;
import br.com.wdc.petshop.domain.vaccine.Vaccine;

/** A pet's vaccines as the actions answer them. */
final class AuxVaccineRows {

    /** The most vaccines a pet has. */
    static final int MOST = 500;

    private AuxVaccineRows() {
    }

    static VaccineRow rowOf(Vaccine vaccine) {
        return new VaccineRow(vaccine.id(), vaccine.pet() == null ? null
                : vaccine.pet()
                        .id(),
                vaccine.name() == null ? "" : vaccine.name(), vaccine.date() == null ? ""
                        : vaccine.date()
                                .toString(),
                vaccine.batch() == null ? "" : vaccine.batch(), vaccine.next() == null ? null
                        : vaccine.next()
                                .toString());
    }
}
