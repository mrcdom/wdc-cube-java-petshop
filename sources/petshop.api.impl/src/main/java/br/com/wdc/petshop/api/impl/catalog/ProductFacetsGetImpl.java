package br.com.wdc.petshop.api.impl.catalog;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.framework.domain.repository.DistinctValues;
import br.com.wdc.petshop.api.catalog.CatalogStructs;
import br.com.wdc.petshop.api.catalog.CatalogStructs.StockFilter;
import br.com.wdc.petshop.api.catalog.ProductFacetsGet;
import br.com.wdc.petshop.api.catalog.ProductFacetsGet.CategoryCount;
import br.com.wdc.petshop.api.catalog.ProductFacetsGet.PriceCount;
import br.com.wdc.petshop.api.catalog.ProductFacetsGet.ProductFacets;
import br.com.wdc.petshop.api.catalog.ProductFacetsGet.StockCount;
import br.com.wdc.petshop.api.catalog.ProductFacetsGet.TagCount;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.impl.catalog.AuxProductFilters.Filters;
import br.com.wdc.petshop.domain.product.ProductCriteria;

/**
 * The facets of the product list, for any member of the staff: the total, every filter applied; each category's own
 * products and each tag's, without their own filter; each stock filter's and each price range's, the other filters
 * applied.
 */
public final class ProductFacetsGetImpl implements ApiCall<ProductFacetsGet, ProductFacets> {

    private final ApiContext context;

    private final Repos repos;

    ProductFacetsGetImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public ProductFacets run(ProductFacetsGet action) {
        this.context.requireUser();
        var products = this.repos.withStockUnit(action.unitId()).products();
        var categories = AuxCategoryTree.read(this.repos);
        var filters = new Filters(action.categoryId(), action.tags(), action.priceMin(), action.priceMax(), action
                .stock(), action.active(), action.supplierId(), action.search(), action.name(), action.sku());
        var every = DistinctValues.Options.limit(DistinctValues.MAX_LIMIT)
                .withBlank(false);
        var byCategory = products.distinctValues("categoryId", AuxProductFilters.criteriaOf(filters.withoutCategory(),
                categories), every)
                .values()
                .stream()
                .map(value -> new CategoryCount(((Number) value.value()).longValue(), (int) value.count()))
                .toList();
        var byTag = products
                .distinctValues("tags", AuxProductFilters.criteriaOf(filters.withoutTags(), categories), every)
                .values()
                .stream()
                .map(value -> new TagCount(String.valueOf(value.value()), (int) value.count()))
                .sorted(Comparator.comparing(TagCount::count, Comparator.reverseOrder()))
                .toList();
        // the total, each stock status' (the price kept) and each price range's (the stock kept), in one query
        var criteria = new ArrayList<ProductCriteria>();
        criteria.add(AuxProductFilters.criteriaOf(filters, categories));
        var withoutStock = filters.withoutStock();
        var statuses = StockFilter.values();
        for (var status : statuses) {
            criteria.add(AuxProductFilters.criteriaOf(new Filters(withoutStock.categoryId(), withoutStock.tags(),
                    withoutStock.priceMin(), withoutStock.priceMax(), status, withoutStock.active(), withoutStock
                            .supplierId(), withoutStock.search(), withoutStock.name(), withoutStock.sku()), categories));
        }
        var withoutPrice = filters.withoutPrice();
        for (var bucket : CatalogStructs.PRICE_BUCKETS) {
            criteria.add(AuxProductFilters.criteriaOf(new Filters(withoutPrice.categoryId(), withoutPrice.tags(), bucket
                    .min(), bucket.max(), withoutPrice.stock(), withoutPrice.active(), withoutPrice.supplierId(),
                    withoutPrice.search(), withoutPrice.name(), withoutPrice.sku()), categories));
        }
        var counts = products.countEach(criteria);
        var stock = new ArrayList<StockCount>();
        for (var i = 0; i < statuses.length; i++) {
            stock.add(new StockCount(statuses[i], counts.get(1 + i)));
        }
        var prices = new ArrayList<PriceCount>();
        for (var i = 0; i < CatalogStructs.PRICE_BUCKETS.size(); i++) {
            var bucket = CatalogStructs.PRICE_BUCKETS.get(i);
            prices.add(new PriceCount(bucket.min(), bucket.max(), counts.get(1 + statuses.length + i)));
        }
        return new ProductFacets(counts.get(0), byCategory, byTag, List.copyOf(stock), List.copyOf(prices));
    }
}
