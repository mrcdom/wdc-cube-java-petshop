package br.com.wdc.petshop.api.impl.catalog;

import java.util.List;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.framework.domain.repository.DistinctValues;
import br.com.wdc.petshop.api.catalog.ProductFacetsGet.TagCount;
import br.com.wdc.petshop.api.catalog.TagQuery;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.domain.product.ProductCriteria;
import br.com.wdc.petshop.domain.product.ProductRepository;

/** The tags in use, for any member of the staff, each with its products, the most used first (the view words them). */
public final class TagQueryImpl implements ApiImpl<TagQuery, List<TagCount>> {

    @Override
    public List<TagCount> run(TagQuery action, ApiContext context) {
        context.requireUser();
        return ProductRepository.BEAN.get()
                .with(PetshopAmbients.of(context))
                .distinctValues("tags", new ProductCriteria(), DistinctValues.Options.limit(DistinctValues.MAX_LIMIT)
                        .withBlank(false))
                .values()
                .stream()
                .map(value -> new TagCount(String.valueOf(value.value()), (int) value.count()))
                .sorted((a, b) -> a.count() != b.count() ? b.count() - a.count() : a.tag()
                        .compareTo(b.tag()))
                .toList();
    }
}
