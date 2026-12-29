package br.com.wdc.petshop.api.impl.catalog;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.framework.domain.criteria.Words;
import br.com.wdc.framework.domain.repository.DistinctValues;
import br.com.wdc.petshop.api.catalog.CatalogStructs;
import br.com.wdc.petshop.api.catalog.ProductSuggest.Suggestion;
import br.com.wdc.petshop.api.catalog.ProductSuggest.SuggestionKind;
import br.com.wdc.petshop.api.catalog.ProductSuggest;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.impl.catalog.AuxProductFilters.Filters;

/**
 * What the product search box suggests, for any member of the staff: the names in the request's language and the SKUs
 * that have the text, accents and case aside, under the list's other filters; those that start with it first, the names
 * before the SKUs of the same rank, cut to the most.
 */
public final class ProductSuggestImpl implements ApiCall<ProductSuggest, List<Suggestion>> {

    private final ApiContext context;

    private final Repos repos;

    ProductSuggestImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public List<Suggestion> run(ProductSuggest action) {
        this.context.requireUser();
        var text = action.search() == null ? ""
                : action.search()
                        .strip();
        if (text.isEmpty()) {
            return List.of();
        }
        var products = this.repos.withStockUnit(action.unitId()).products();
        var criteria = AuxProductFilters.criteriaOf(
                new Filters(action.categoryId(), action.tags(), action.priceMin(), action
                        .priceMax(), action.stock(), action.active(), action.supplierId(), null, null, null),
                AuxCategoryTree.read(
                        this.repos));
        var options = DistinctValues.Options.limit(CatalogStructs.SUGGESTIONS_MAX)
                .withText(text);
        var folded = Words.fold(text);
        record Ranked(Suggestion suggestion, int rank, int index) {
        }
        var all = new ArrayList<Ranked>();
        for (var kind : SuggestionKind.values()) {
            for (var value : products.distinctValues(kind == SuggestionKind.NAME ? "name" : "sku", criteria, options)
                    .values()) {
                if (value.value() == null) {
                    continue;
                }
                var shown = String.valueOf(value.value());
                all.add(new Ranked(new Suggestion(kind, shown, (int) value.count()), Words.fold(shown)
                        .startsWith(folded) ? 0 : 1, all.size()));
            }
        }
        return all.stream()
                .sorted(Comparator.comparingInt(Ranked::rank)
                        .thenComparingInt(Ranked::index))
                .limit(CatalogStructs.SUGGESTIONS_MAX)
                .map(Ranked::suggestion)
                .toList();
    }
}
