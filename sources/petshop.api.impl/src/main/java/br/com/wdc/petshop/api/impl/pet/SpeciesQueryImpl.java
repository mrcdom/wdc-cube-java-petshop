package br.com.wdc.petshop.api.impl.pet;

import java.text.Collator;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.pet.SpeciesQuery;
import br.com.wdc.petshop.api.pet.SpeciesQuery.SpeciesRow;
import br.com.wdc.petshop.domain.breed.BreedCriteria;
import br.com.wdc.petshop.domain.breed.BreedRepository;
import br.com.wdc.petshop.domain.pet.PetCriteria;
import br.com.wdc.petshop.domain.pet.PetRepository;
import br.com.wdc.petshop.domain.species.Species;
import br.com.wdc.petshop.domain.species.SpeciesCriteria;
import br.com.wdc.petshop.domain.species.SpeciesRepository;

/** The species, by name in the request's language, with their breed and pet counts. */
public final class SpeciesQueryImpl implements ApiImpl<SpeciesQuery, List<SpeciesRow>> {

    @Override
    public List<SpeciesRow> run(SpeciesQuery action, ApiContext context) {
        context.requireUser();
        var ambient = PetshopAmbients.of(context);
        var breeds = BreedRepository.BEAN.get()
                .with(ambient);
        var pets = PetRepository.BEAN.get()
                .with(ambient);
        var pv = ProjectionValues.INSTANCE;
        var collator = Collator.getInstance(Locale.forLanguageTag(context.language()));
        collator.setStrength(Collator.PRIMARY);
        return SpeciesRepository.BEAN.get()
                .with(ambient)
                .fetch(new SpeciesCriteria().withProjection(new Species().withId(pv.str)
                        .withName(pv.str)), 0, 100)
                .stream()
                .sorted(Comparator.comparing((Species each) -> each.name() == null ? "" : each.name(), collator)
                        .thenComparing(Species::id))
                .map(each -> new SpeciesRow(each.id(), each.name() == null ? "" : each.name(), breeds.count(
                        new BreedCriteria().withSpeciesId(each.id())), pets.count(new PetCriteria().withSpeciesId(each
                                .id()))))
                .toList();
    }
}
