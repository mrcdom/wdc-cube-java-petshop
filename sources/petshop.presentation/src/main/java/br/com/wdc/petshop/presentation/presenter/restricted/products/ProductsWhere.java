package br.com.wdc.petshop.presentation.presenter.restricted.products;

import java.util.List;

import br.com.wdc.framework.commons.lang.SortTerm;
import br.com.wdc.petshop.api.catalog.CatalogStructs.ProductSort;
import br.com.wdc.petshop.api.catalog.CatalogStructs.StockFilter;

/**
 * The products' list as the address carries it: the search's words, or the exact name or SKU of a suggestion chosen;
 * the category (and its descendants), the tags (all of them), the price range in cents, the stock filter; the page
 * from 1, its size and the order (empty: by name).
 */
public record ProductsWhere(String search, String name, String sku, Long category, List<String> tags, Integer priceMin,
        Integer priceMax, StockFilter stock, int page, int size, List<SortTerm<ProductSort>> sort) {

    /** No filter: the first page of every product, by name. */
    public static final ProductsWhere NONE = new ProductsWhere(null, null, null, null, List.of(), null, null, null, 1,
            ProductsKeys.PAGE_SIZES.get(0), List.of());

    public ProductsWhere {
        tags = tags == null ? List.of() : List.copyOf(tags);
        sort = sort == null ? List.of() : List.copyOf(sort);
    }

    /** The same filters, on another page. */
    public ProductsWhere onPage(int to) {
        return new ProductsWhere(search, name, sku, category, tags, priceMin, priceMax, stock, to, size, sort);
    }

    /** The same page and order, the filters as in {@code filters}, from the first page. */
    public ProductsWhere filtered(String search, String name, String sku, Long category, List<String> tags,
            Integer priceMin, Integer priceMax, StockFilter stock) {
        return new ProductsWhere(search, name, sku, category, tags, priceMin, priceMax, stock, 1, size, sort);
    }

    /** Whether any filter is on. */
    public boolean isFiltered() {
        return search != null || name != null || sku != null || category != null || !tags.isEmpty() || priceMin != null
                || stock != null;
    }

    /** The filters alone: what the facets depend on. */
    public ProductsWhere filters() {
        return new ProductsWhere(search, name, sku, category, tags, priceMin, priceMax, stock, 1, 0, List.of());
    }
}
