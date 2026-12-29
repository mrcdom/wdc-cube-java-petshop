package br.com.wdc.petshop.api.impl.pet;

import static br.com.wdc.framework.domain.projection.ProjectionValues.PV;

import java.util.Comparator;
import java.util.List;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.impl.Codes;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.pet.BreedQuery.BreedRow;
import br.com.wdc.petshop.api.pet.BreedQuery;
import br.com.wdc.petshop.api.pet.PetStructs;
import br.com.wdc.petshop.domain.breed.Breed;
import br.com.wdc.petshop.domain.breed.BreedCriteria;
import br.com.wdc.petshop.i18n.Collation;

/** The breeds, of a species or all, by name in the request's language, with their pet counts. */
public final class BreedQueryImpl implements ApiImpl<BreedQuery, List<BreedRow>> {

    /** The most breeds the chain has. */
    private static final int MOST = 1000;

    @Override
    public List<BreedRow> run(BreedQuery action, ApiContext context) {
        context.requireUser();
        var repos = Repos.of(context);
        var breeds = repos.breeds();
        var speciesId = action.speciesId() == null || action.speciesId()
                .isEmpty() ? null : action.speciesId();
        var collator = Collation.of(context.language());
        // each breed's pets counted in the same query (a derived count of the projection)
        return breeds.fetch(new BreedCriteria()
                .withSpeciesId(speciesId)
                .withProjection(breeds.newProjection()
                        .withPetCount(PV.i32)), 0, MOST)
                .stream()
                .sorted(Comparator.comparing((Breed each) -> each.name() == null ? "" : each.name(), collator)
                        .thenComparing(Breed::id))
                .map(each -> new BreedRow(each.id(), each.species() == null ? "" : each.species()
                        .id(), each.group() == null ? "" : each.group(), each.name() == null ? "" : each.name(), each
                                .size() == null ? null : Codes.as(PetStructs.AnimalSize.class, each.size()),
                        each.petCount() == null ? 0 : each.petCount()))
                .toList();
    }
}
