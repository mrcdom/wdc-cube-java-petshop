package br.com.wdc.petshop.api.impl.catalog;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.framework.domain.repository.DistinctValues;
import br.com.wdc.petshop.api.catalog.CatalogStructs;
import br.com.wdc.petshop.api.catalog.CatalogStructs.StockFilter;
import br.com.wdc.petshop.api.catalog.ProductFacetsGet;
import br.com.wdc.petshop.api.catalog.ProductFacetsGet.CategoryCount;
import br.com.wdc.petshop.api.catalog.ProductFacetsGet.PriceCount;
import br.com.wdc.petshop.api.catalog.ProductFacetsGet.ProductFacets;
import br.com.wdc.petshop.api.catalog.ProductFacetsGet.StockCount;
import br.com.wdc.petshop.api.catalog.ProductFacetsGet.TagCount;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.impl.catalog.AuxProductFilters.Filters;
import br.com.wdc.petshop.domain.product.ProductRepository;

/**
 * The facets of the product list, for any member of the staff: the total, every filter applied; each category's own
 * products and each tag's, without their own filter; each stock filter's and each price range's, the other filters
 * applied.
 */
public final class ProductFacetsGetImpl implements ApiImpl<ProductFacetsGet, ProductFacets> {

    @Override
    public ProductFacets run(ProductFacetsGet action, ApiContext context) {
        context.requireUser();
        var ambient = PetshopAmbients.of(context);
        var products = ProductRepository.BEAN.get()
                .with(ambient.withStockUnit(action.unitId()));
        var categories = AuxCategoryTree.read(ambient);
        var filters = new Filters(action.categoryId(), action.tags(), action.priceMin(), action.priceMax(), action
                .stock(), action.active(), action.supplierId(), action.search(), action.name(), action.sku());
        var total = products.count(AuxProductFilters.criteriaOf(filters, categories));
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
        var stock = new ArrayList<StockCount>();
        var withoutStock = filters.withoutStock();
        for (var status : StockFilter.values()) {
            var one = new Filters(withoutStock.categoryId(), withoutStock.tags(), withoutStock.priceMin(), withoutStock
                    .priceMax(), status, withoutStock.active(), withoutStock.supplierId(), withoutStock.search(),
                    withoutStock.name(), withoutStock.sku());
            stock.add(new StockCount(status, products.count(AuxProductFilters.criteriaOf(one, categories))));
        }
        var prices = new ArrayList<PriceCount>();
        var withoutPrice = filters.withoutPrice();
        for (var bucket : CatalogStructs.PRICE_BUCKETS) {
            var one = new Filters(withoutPrice.categoryId(), withoutPrice.tags(), bucket.min(), bucket.max(),
                    withoutPrice.stock(), withoutPrice.active(), withoutPrice.supplierId(), withoutPrice.search(),
                    withoutPrice.name(), withoutPrice.sku());
            prices.add(new PriceCount(bucket.min(), bucket.max(), products.count(AuxProductFilters.criteriaOf(one,
                    categories))));
        }
        return new ProductFacets(total, byCategory, byTag, List.copyOf(stock), List.copyOf(prices));
    }
}
