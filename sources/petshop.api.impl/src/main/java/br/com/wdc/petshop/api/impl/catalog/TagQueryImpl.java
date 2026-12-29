package br.com.wdc.petshop.api.impl.catalog;

import java.util.Comparator;
import java.util.List;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.framework.domain.repository.DistinctValues;
import br.com.wdc.petshop.api.catalog.ProductFacetsGet.TagCount;
import br.com.wdc.petshop.api.catalog.TagQuery;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.domain.product.ProductCriteria;

/** The tags in use, for any member of the staff, each with its products, the most used first (the view words them). */
public final class TagQueryImpl implements ApiCall<TagQuery, List<TagCount>> {

    private final ApiContext context;

    private final Repos repos;

    TagQueryImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public List<TagCount> run(TagQuery action) {
        this.context.requireUser();
        return this.repos.products()
                .distinctValues("tags", new ProductCriteria(), DistinctValues.Options.limit(DistinctValues.MAX_LIMIT)
                        .withBlank(false))
                .values()
                .stream()
                .map(value -> new TagCount(String.valueOf(value.value()), (int) value.count()))
                // the most used first, then by name (the counts compared as numbers, never as boxes)
                .sorted(Comparator.comparing(TagCount::count, Comparator.reverseOrder())
                        .thenComparing(TagCount::tag))
                .toList();
    }
}
