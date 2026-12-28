package br.com.wdc.petshop.api.impl.pet;

import java.util.ArrayList;
import java.util.List;

import br.com.wdc.framework.domain.exception.InvalidRequestException;
import br.com.wdc.petshop.api.pet.PetQuery;
import br.com.wdc.petshop.domain.AnimalSize;
import br.com.wdc.petshop.domain.SortTerm;
import br.com.wdc.petshop.domain.pet.PetCriteria;

/** The pets' list as the request asks it: the words, the species, the size, the owner, and the order. */
final class AuxPetFilters {

    private AuxPetFilters() {
    }

    /** The most terms an order takes. */
    static final int MAX_SORT_TERMS = 4;

    /** A size of the request (S, M, L or XL); {@code null} for none; another, an invalid input. */
    static AnimalSize sizeOf(String size) {
        if (size == null || size.isEmpty()) {
            return null;
        }
        try {
            return AnimalSize.valueOf(size);
        } catch (IllegalArgumentException wrong) {
            throw new InvalidRequestException("animalSize: S, M, L or XL");
        }
    }

    static PetCriteria filters(String search, String speciesId, AnimalSize size, Long customerId) {
        return new PetCriteria().withSearch(search)
                .withSpeciesId(speciesId == null || speciesId.isEmpty() ? null : speciesId)
                .withSize(size)
                .withCustomerId(customerId);
    }

    /** The order of the request ({@code field:asc}, ...); by name when none. An unknown field is an invalid input. */
    static List<SortTerm<PetCriteria.Field>> orderOf(List<String> sort) {
        var terms = new ArrayList<SortTerm<PetCriteria.Field>>();
        for (var term : sort == null ? List.<String>of() : sort) {
            var parts = term.split(":", -1);
            var direction = parts.length > 1 ? parts[1] : "asc";
            if (!PetQuery.SORT_FIELDS.contains(parts[0]) || !(direction.equals("asc") || direction.equals("desc"))) {
                throw new InvalidRequestException("sort: field:asc or field:desc, the field one of "
                        + PetQuery.SORT_FIELDS);
            }
            var field = switch (parts[0]) {
            case "id" -> PetCriteria.Field.ID;
            case "customerName" -> PetCriteria.Field.CUSTOMER_NAME;
            case "speciesName" -> PetCriteria.Field.SPECIES_NAME;
            case "breedName" -> PetCriteria.Field.BREED_NAME;
            case "birth" -> PetCriteria.Field.BIRTH;
            case "size" -> PetCriteria.Field.SIZE;
            default -> PetCriteria.Field.NAME;
            };
            terms.add(direction.equals("desc") ? SortTerm.desc(field) : SortTerm.asc(field));
        }
        if (terms.size() > MAX_SORT_TERMS) {
            throw new InvalidRequestException("sort: at most " + MAX_SORT_TERMS + " terms");
        }
        return terms.isEmpty() ? List.of(SortTerm.asc(PetCriteria.Field.NAME)) : terms;
    }
}
