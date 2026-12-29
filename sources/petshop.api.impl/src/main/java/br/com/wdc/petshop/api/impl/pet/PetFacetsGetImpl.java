package br.com.wdc.petshop.api.impl.pet;

import java.util.ArrayList;
import java.util.Comparator;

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
import br.com.wdc.petshop.domain.pet.PetCriteria;
import br.com.wdc.petshop.domain.pet.PetRepository;
import br.com.wdc.petshop.domain.species.Species;
import br.com.wdc.petshop.domain.species.SpeciesCriteria;
import br.com.wdc.petshop.domain.species.SpeciesRepository;
import br.com.wdc.petshop.i18n.Collation;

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
        var pv = ProjectionValues.INSTANCE;
        var collator = Collation.of(context.language());
        var species = SpeciesRepository.BEAN.get()
                .with(ambient)
                .fetch(new SpeciesCriteria().withProjection(new Species().withId(pv.str)
                        .withName(pv.str)), 0, 100)
                .stream()
                .sorted(Comparator.comparing((Species each) -> each.name() == null ? "" : each.name(), collator)
                        .thenComparing(Species::id))
                .toList();
        var sizes = AnimalSize.values();
        // the total, each species' (the size kept) and each size's (the species kept), in one query
        var criteria = new ArrayList<PetCriteria>();
        criteria.add(AuxPetFilters.filters(action.search(), speciesId, size, action.customerId()));
        species.forEach(each -> criteria.add(AuxPetFilters.filters(action.search(), each.id(), size, action
                .customerId())));
        for (var each : sizes) {
            criteria.add(AuxPetFilters.filters(action.search(), speciesId, each, action.customerId()));
        }
        var counts = pets.countEach(criteria);
        var bySpecies = new ArrayList<SpeciesCount>();
        for (var i = 0; i < species.size(); i++) {
            var each = species.get(i);
            bySpecies.add(new SpeciesCount(each.id(), each.name() == null ? "" : each.name(), counts.get(1 + i)));
        }
        var bySize = new ArrayList<SizeCount>();
        for (var i = 0; i < sizes.length; i++) {
            bySize.add(new SizeCount(Codes.as(PetStructs.AnimalSize.class, sizes[i]), counts.get(1 + species.size()
                    + i)));
        }
        return new PetFacets(counts.get(0), bySpecies, bySize);
    }
}
