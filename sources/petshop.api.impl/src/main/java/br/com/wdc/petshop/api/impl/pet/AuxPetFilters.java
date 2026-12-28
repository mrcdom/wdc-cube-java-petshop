package br.com.wdc.petshop.api.impl.pet;

import java.util.List;

import br.com.wdc.framework.commons.lang.SortTerm;
import br.com.wdc.petshop.api.impl.Codes;
import br.com.wdc.petshop.api.pet.PetStructs;
import br.com.wdc.petshop.api.pet.PetStructs.PetSort;
import br.com.wdc.petshop.domain.AnimalSize;
import br.com.wdc.petshop.domain.pet.PetCriteria;

/** The pets' list as the request asks it: the words, the species, the size, the owner, and the order. */
final class AuxPetFilters {

    private AuxPetFilters() {
    }

    /** The most terms an order takes. */

    /** A size of the request (S, M, L or XL); {@code null} for none; another, an invalid input. */
    static AnimalSize sizeOf(PetStructs.AnimalSize size) {
        return Codes.as(AnimalSize.class, size);
    }

    static PetCriteria filters(String search, String speciesId, AnimalSize size, Long customerId) {
        return new PetCriteria().withSearch(search)
                .withSpeciesId(speciesId == null || speciesId.isEmpty() ? null : speciesId)
                .withSize(size)
                .withCustomerId(customerId);
    }

    /** The order asked, by name when none: the contract refused a term that does not read. */
    static List<SortTerm<PetCriteria.Field>> orderOf(List<SortTerm<PetSort>> sort) {
        var order = SortTerm.as(sort, PetCriteria.Field.class);
        return order.isEmpty() ? List.of(SortTerm.asc(PetCriteria.Field.NAME)) : order;
    }
}
