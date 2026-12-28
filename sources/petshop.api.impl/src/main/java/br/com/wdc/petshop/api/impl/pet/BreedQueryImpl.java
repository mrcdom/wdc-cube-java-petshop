package br.com.wdc.petshop.api.impl.pet;

import java.text.Collator;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.impl.Codes;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.pet.BreedQuery.BreedRow;
import br.com.wdc.petshop.api.pet.BreedQuery;
import br.com.wdc.petshop.api.pet.PetStructs;
import br.com.wdc.petshop.domain.breed.Breed;
import br.com.wdc.petshop.domain.breed.BreedCriteria;
import br.com.wdc.petshop.domain.breed.BreedRepository;
import br.com.wdc.petshop.domain.pet.PetCriteria;
import br.com.wdc.petshop.domain.pet.PetRepository;

/** The breeds, of a species or all, by name in the request's language, with their pet counts. */
public final class BreedQueryImpl implements ApiImpl<BreedQuery, List<BreedRow>> {

    /** The most breeds the chain has. */
    private static final int MOST = 1000;

    @Override
    public List<BreedRow> run(BreedQuery action, ApiContext context) {
        context.requireUser();
        var ambient = PetshopAmbients.of(context);
        var breeds = BreedRepository.BEAN.get()
                .with(ambient);
        var pets = PetRepository.BEAN.get()
                .with(ambient);
        var speciesId = action.speciesId() == null || action.speciesId()
                .isEmpty() ? null : action.speciesId();
        var collator = Collator.getInstance(Locale.forLanguageTag(context.language()));
        collator.setStrength(Collator.PRIMARY);
        return breeds.fetch(new BreedCriteria().withSpeciesId(speciesId)
                .withProjection(breeds.newProjection()), 0, MOST)
                .stream()
                .sorted(Comparator.comparing((Breed each) -> each.name() == null ? "" : each.name(), collator)
                        .thenComparing(Breed::id))
                .map(each -> new BreedRow(each.id(), each.species() == null ? "" : each.species()
                        .id(), each.group() == null ? "" : each.group(), each.name() == null ? "" : each.name(), each
                                .size() == null ? null : Codes.as(PetStructs.AnimalSize.class, each.size()),
                        pets.count(new PetCriteria().withBreedId(each.id()))))
                .toList();
    }
}
