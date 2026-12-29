package br.com.wdc.petshop.api.impl.catalog;

import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.framework.commons.lang.SortTerm;
import br.com.wdc.petshop.api.catalog.CatalogStructs.ProductSort;
import br.com.wdc.petshop.api.catalog.ProductQuery;
import br.com.wdc.petshop.api.catalog.ProductQuery.ProductPage;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.impl.catalog.AuxProductFilters.Filters;
import br.com.wdc.petshop.domain.product.ProductCriteria;

/**
 * A page of products, for any member of the staff: the list's filters, the stock at a unit or at every unit, in the
 * order asked (by name in the request's language when none is); past the last page, the last.
 */
public final class ProductQueryImpl implements ApiCall<ProductQuery, ProductPage> {

    private final ApiContext context;

    private final Repos repos;

    ProductQueryImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public ProductPage run(ProductQuery action) {
        this.context.requireUser();
        var products = this.repos.withStockUnit(action.unitId()).products();
        var categories = AuxCategoryTree.read(this.repos);
        var criteria = AuxProductFilters.criteriaOf(filtersOf(action), categories)
                .withOrderBy(orderOf(action.sort()));
        // past the last page, the last
        var asked = Objects.requireNonNullElse(action.page(), 0);
        var size = Objects.requireNonNullElse(action.size(), ProductQuery.DEFAULT_SIZE);
        var page = products.fetchPage(criteria.withProjection(AuxProductRows.rowProjection()), asked, size);
        var rows = page.items()
                .stream()
                .map(product -> AuxProductRows.rowOf(product, categories))
                .toList();
        return new ProductPage(rows, page.page(), page.totalPages(), page.totalItems());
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
