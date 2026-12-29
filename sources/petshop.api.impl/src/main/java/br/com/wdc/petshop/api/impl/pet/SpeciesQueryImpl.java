package br.com.wdc.petshop.api.impl.pet;

import java.util.Comparator;
import java.util.List;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.pet.SpeciesQuery;
import br.com.wdc.petshop.api.pet.SpeciesQuery.SpeciesRow;
import br.com.wdc.petshop.domain.species.Species;
import br.com.wdc.petshop.domain.species.SpeciesCriteria;
import br.com.wdc.petshop.i18n.Collation;

/** The species, by name in the request's language, with their breed and pet counts. */
public final class SpeciesQueryImpl implements ApiImpl<SpeciesQuery, List<SpeciesRow>> {

    @Override
    public List<SpeciesRow> run(SpeciesQuery action, ApiContext context) {
        context.requireUser();
        var repos = Repos.of(context);
        var pv = ProjectionValues.INSTANCE;
        var collator = Collation.of(context.language());
        return repos.species()
                // each species' breeds and pets counted in the same query
                .fetch(new SpeciesCriteria().withProjection(new Species().withId(pv.str)
                        .withName(pv.str)
                        .withBreedCount(pv.i32)
                        .withPetCount(pv.i32)), 0, 100)
                .stream()
                .sorted(Comparator.comparing((Species each) -> each.name() == null ? "" : each.name(), collator)
                        .thenComparing(Species::id))
                .map(each -> new SpeciesRow(each.id(), each.name() == null ? "" : each.name(), countOf(each
                        .breedCount()), countOf(each.petCount())))
                .toList();
    }

    private static int countOf(Integer count) {
        return count == null ? 0 : count;
    }
}
