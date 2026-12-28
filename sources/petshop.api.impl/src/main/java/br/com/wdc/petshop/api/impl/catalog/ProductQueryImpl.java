package br.com.wdc.petshop.api.impl.catalog;

import java.util.ArrayList;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.framework.domain.exception.InvalidRequestException;
import br.com.wdc.petshop.api.catalog.ProductQuery;
import br.com.wdc.petshop.api.catalog.ProductQuery.ProductPage;
import br.com.wdc.petshop.api.impl.Pages;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.impl.catalog.AuxProductFilters.Filters;
import br.com.wdc.petshop.domain.SortTerm;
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

    /** The terms asked for, {@code field:asc} or {@code field:desc}; by name when none is. */
    static java.util.List<SortTerm<ProductCriteria.Field>> orderOf(java.util.List<String> sort) {
        var terms = new ArrayList<SortTerm<ProductCriteria.Field>>();
        for (var term : sort == null ? java.util.List.<String>of() : sort) {
            var parts = term.split(":", -1);
            if (parts.length != 2 || !ProductQuery.SORT_FIELDS.contains(parts[0])
                    || !parts[1].equals("asc") && !parts[1]
                            .equals("desc")) {
                throw new InvalidRequestException(
                        "sort: field:asc or field:desc, the fields of " + ProductQuery.SORT_FIELDS);
            }
            var field = switch (parts[0]) {
            case "id" -> ProductCriteria.Field.ID;
            case "sku" -> ProductCriteria.Field.SKU;
            case "categoryName" -> ProductCriteria.Field.CATEGORY_NAME;
            case "price" -> ProductCriteria.Field.PRICE;
            case "cost" -> ProductCriteria.Field.COST;
            case "stock" -> ProductCriteria.Field.STOCK;
            case "supplierName" -> ProductCriteria.Field.SUPPLIER_NAME;
            case "active" -> ProductCriteria.Field.ACTIVE;
            default -> ProductCriteria.Field.NAME;
            };
            terms.add(parts[1].equals("desc") ? SortTerm.desc(field) : SortTerm.asc(field));
        }
        return terms.isEmpty() ? java.util.List.of(SortTerm.asc(ProductCriteria.Field.NAME)) : terms;
    }
}
