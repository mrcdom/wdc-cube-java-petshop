package br.com.wdc.petshop.api.impl.catalog;

import java.util.List;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.framework.commons.lang.SortTerm;
import br.com.wdc.petshop.api.catalog.CatalogStructs.ProductSort;
import br.com.wdc.petshop.api.catalog.ProductQuery;
import br.com.wdc.petshop.api.catalog.ProductQuery.ProductPage;
import br.com.wdc.petshop.api.impl.Pages;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.impl.catalog.AuxProductFilters.Filters;
import br.com.wdc.petshop.domain.product.ProductCriteria;
import br.com.wdc.petshop.domain.product.ProductRepository;

/**
 * A page of products, for any member of the staff: the list's filters, the stock at a unit or at every unit, in the
 * order asked (by name in the request's language when none is); past the last page, the last.
 */
public final class ProductQueryImpl implements ApiImpl<ProductQuery, ProductPage> {

    @Override
    public ProductPage run(ProductQuery action, ApiContext context) {
        context.requireUser();
        var ambient = PetshopAmbients.of(context);
        var products = ProductRepository.BEAN.get()
                .with(ambient.withStockUnit(action.unitId()));
        var categories = AuxCategoryTree.read(ambient);
        var criteria = AuxProductFilters.criteriaOf(filtersOf(action), categories)
                .withOrderBy(orderOf(action.sort()));
        var total = products.count(criteria);
        var pages = Pages.of(action.page(), action.size(), ProductQuery.DEFAULT_SIZE, total);
        var rows = products.fetch(criteria.withProjection(AuxProductRows.rowProjection()), pages.offset(), pages.size())
                .stream()
                .map(product -> AuxProductRows.rowOf(product, categories))
                .toList();
        return new ProductPage(rows, pages.page(), pages.totalPages(), total);
    }

    static Filters filtersOf(ProductQuery action) {
        return new Filters(action.categoryId(), action.tags(), action.priceMin(), action.priceMax(), action.stock(),
                action.active(), action.supplierId(), action.search(), action.name(), action.sku());
    }

    /** The order asked, by name when none: the contract refused a term that does not read. */
    static List<SortTerm<ProductCriteria.Field>> orderOf(List<SortTerm<ProductSort>> sort) {
        var order = SortTerm.as(sort, ProductCriteria.Field.class);
        return order.isEmpty() ? List.of(SortTerm.asc(ProductCriteria.Field.NAME)) : order;
    }
}
