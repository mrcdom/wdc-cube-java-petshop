package br.com.wdc.petshop.api.impl.pet;

import java.text.Collator;
import java.util.Comparator;
import java.util.Locale;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.impl.Codes;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.pet.PetFacetsGet.PetFacets;
import br.com.wdc.petshop.api.pet.PetFacetsGet.SizeCount;
import br.com.wdc.petshop.api.pet.PetFacetsGet.SpeciesCount;
import br.com.wdc.petshop.api.pet.PetFacetsGet;
import br.com.wdc.petshop.api.pet.PetStructs;
import br.com.wdc.petshop.domain.AnimalSize;
import br.com.wdc.petshop.domain.pet.PetRepository;
import br.com.wdc.petshop.domain.species.Species;
import br.com.wdc.petshop.domain.species.SpeciesCriteria;
import br.com.wdc.petshop.domain.species.SpeciesRepository;

/**
 * The counts of the pet list's panel: the total under every filter, each species' under the others (every species, by
 * name in the request's language), each size's under the others (from the smallest).
 */
public final class PetFacetsGetImpl implements ApiImpl<PetFacetsGet, PetFacets> {

    @Override
    public PetFacets run(PetFacetsGet action, ApiContext context) {
        context.requireUser();
        var ambient = PetshopAmbients.of(context);
        var pets = PetRepository.BEAN.get()
                .with(ambient);
        var size = AuxPetFilters.sizeOf(action.animalSize());
        var speciesId = action.speciesId();
        var total = pets.count(AuxPetFilters.filters(action.search(), speciesId, size, action.customerId()));
        var pv = ProjectionValues.INSTANCE;
        var collator = Collator.getInstance(Locale.forLanguageTag(context.language()));
        collator.setStrength(Collator.PRIMARY);
        var species = SpeciesRepository.BEAN.get()
                .with(ambient)
                .fetch(new SpeciesCriteria().withProjection(new Species().withId(pv.str)
                        .withName(pv.str)), 0, 100)
                .stream()
                .sorted(Comparator.comparing((Species each) -> each.name() == null ? "" : each.name(), collator)
                        .thenComparing(Species::id))
                .map(each -> new SpeciesCount(each.id(), each.name() == null ? "" : each.name(),
                        pets.count(AuxPetFilters.filters(action.search(), each.id(), size, action.customerId()))))
                .toList();
        var sizes = java.util.Arrays.stream(AnimalSize.values())
                .map(each -> new SizeCount(Codes.as(PetStructs.AnimalSize.class, each),
                        pets.count(AuxPetFilters.filters(action.search(), speciesId, each,
                                action.customerId()))))
                .toList();
        return new PetFacets(total, species, sizes);
    }
}
