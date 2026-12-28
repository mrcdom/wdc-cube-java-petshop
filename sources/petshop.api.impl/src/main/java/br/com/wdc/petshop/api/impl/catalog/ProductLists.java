package br.com.wdc.petshop.api.impl.catalog;

import java.util.List;
import java.util.Set;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.domain.exception.InvalidRequestException;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.catalog.CatalogStructs;
import br.com.wdc.petshop.api.catalog.CatalogStructs.ProductRow;
import br.com.wdc.petshop.domain.category.Category;
import br.com.wdc.petshop.domain.product.Product;
import br.com.wdc.petshop.domain.product.ProductCriteria;
import br.com.wdc.petshop.domain.product.ProductTag;
import br.com.wdc.petshop.domain.stocklevel.StockStatus;
import br.com.wdc.petshop.domain.supplier.Supplier;

/**
 * The product list's filters as the repository's criteria, shared by the list, its facets and the search box's
 * suggestions: the category and its descendants, every tag, the price range, the stock status (ALERT: low or out of
 * stock), active, supplier, the search's words, and the exact name or SKU (a suggestion chosen). An absent filter adds
 * nothing. And a product as the list shows it.
 */
final class ProductLists {

    private ProductLists() {
    }

    /** What the list's actions filter by. */
    record Filters(Long categoryId, List<String> tags, Integer priceMin, Integer priceMax, String stock, Boolean active,
            Long supplierId, String search, String name, String sku) {

        Filters withoutCategory() {
            return new Filters(null, tags, priceMin, priceMax, stock, active, supplierId, search, name, sku);
        }

        Filters withoutTags() {
            return new Filters(categoryId, List.of(), priceMin, priceMax, stock, active, supplierId, search, name, sku);
        }

        Filters withoutStock() {
            return new Filters(categoryId, tags, priceMin, priceMax, null, active, supplierId, search, name, sku);
        }

        Filters withoutPrice() {
            return new Filters(categoryId, tags, null, null, stock, active, supplierId, search, name, sku);
        }
    }

    /** The criteria of the filters; {@code PRICE_RANGE} when the range's start is past its end. */
    static ProductCriteria criteriaOf(Filters filters, Categories categories) {
        if (filters.priceMin() != null && filters.priceMax() != null && filters.priceMin() > filters.priceMax()) {
            throw new ApiException(CatalogStructs.Error.PRICE_RANGE);
        }
        var stock = filters.stock() == null || filters.stock()
                .isEmpty() ? null : filters.stock();
        if (stock != null && !CatalogStructs.STOCK_FILTERS.contains(stock)) {
            throw new InvalidRequestException("stock: OK, LOW, OUT_OF_STOCK or ALERT");
        }
        var criteria = new ProductCriteria().withSearch(blankless(filters.search()))
                .withSupplierId(filters.supplierId())
                .withActive(filters.active())
                .withName(blankless(filters.name()))
                .withSku(blankless(filters.sku()));
        if (filters.categoryId() != null) {
            var ids = categories.withDescendants(filters.categoryId());
            criteria.categoryId()
                    .in(ids.isEmpty() ? Set.of(-1L) : ids);
        }
        if (filters.tags() != null && !filters.tags()
                .isEmpty()) {
            criteria.tags()
                    .all(filters.tags());
        }
        if (filters.priceMin() != null || filters.priceMax() != null) {
            criteria.price()
                    .between(filters.priceMin(), filters.priceMax());
        }
        if ("ALERT".equals(stock)) {
            criteria.withAlert(Boolean.TRUE);
        } else if (stock != null) {
            criteria.withStockStatus(StockStatus.valueOf(stock));
        }
        return criteria;
    }

    private static String blankless(String text) {
        return text == null || text.isBlank() ? null : text.strip();
    }

    /** A row's projection: the product, its category's and supplier's names, its tags and stock. */
    static Product rowProjection() {
        var pv = ProjectionValues.INSTANCE;
        return new Product().withId(pv.i64)
                .withSku(pv.str)
                .withEan(pv.str)
                .withName(pv.str)
                .withLine(pv.str)
                .withCategory(new Category().withId(pv.i64)
                        .withName(pv.str))
                .withTags(pv.singletonList(new ProductTag().withTag(pv.str), null))
                .withPrice(pv.i32)
                .withCost(pv.i32)
                .withSupplier(new Supplier().withId(pv.i64)
                        .withName(pv.str))
                .withActive(pv.bool)
                .withStock(pv.i32)
                .withMinimum(pv.i32);
    }

    static ProductRow rowOf(Product product, Categories categories) {
        var categoryId = product.category() == null ? null : product.category()
                .id();
        var stock = product.stock() == null ? 0 : product.stock();
        var minimum = product.minimum() == null ? 0 : product.minimum();
        return new ProductRow(product.id(), text(product.sku()), text(product.ean()), text(product.name()), text(product
                .line()), categoryId,
                product.category() == null ? "" : text(product.category()
                        .name()),
                categories.pathOf(categoryId), product.tags() == null ? List.of()
                        : product.tags()
                                .stream()
                                .map(ProductTag::tag)
                                .toList(),
                product.price(), product.cost(), product.supplier() == null ? null
                        : product.supplier()
                                .id(),
                product.supplier() == null ? "" : text(product.supplier()
                        .name()),
                product.active(), stock, minimum, StockStatus.of(stock, minimum)
                        .name());
    }

    static String text(String value) {
        return value == null ? "" : value;
    }
}
