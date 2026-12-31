package br.com.wdc.petshop.presentation.presenter.restricted.products.list;

import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.commons.lang.SortTerm;
import br.com.wdc.framework.cube.ErrorProp;
import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.EventOf2;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.api.catalog.CatalogStructs.ProductSort;
import br.com.wdc.petshop.api.catalog.CatalogStructs.StockFilter;
import br.com.wdc.petshop.api.catalog.CatalogStructs.StockStatus;
import br.com.wdc.petshop.i18n.Message;
import br.com.wdc.petshop.presentation.presenter.restricted.products.ProductsKeys;

/**
 * The products' list ({@link ProductListPresenter}): the filters in force (from the address), the panel (the
 * categories' tree, the tags' cloud, the stock filters and the price ranges, each with its products under the other
 * filters), the search box (a child), the page the server sorts and pages, and the catalog's doors (a new product, the
 * import, the categories). The view words the codes and formats the money.
 */
public class ProductListScope extends Scope {

    public static final String CLASS_ID = "44147819f070";

    /** The search box (a child of its own). */
    public final Prop<Scope> searchBox = prop("searchBox");

    /** The search's words in force; {@code null}: none. */
    public final Prop<String> search = prop("search");

    /** The exact name of a suggestion chosen; {@code null}: none. */
    public final Prop<String> name = prop("name");

    /** The exact SKU of a suggestion chosen; {@code null}: none. */
    public final Prop<String> sku = prop("sku");

    /** The category in force (and its descendants); {@code null}: every one. */
    public final Prop<Long> category = prop("category");

    /** The tags in force: all of them. */
    public final Prop<List<String>> selectedTags = prop("selectedTags", List.of());

    /** The price range in force, in cents; {@code null}: none. */
    public final Prop<Integer> priceMin = prop("priceMin");

    public final Prop<Integer> priceMax = prop("priceMax");

    /** The price filter's bounds, in cents. */
    public final Prop<Integer> priceFloor = prop("priceFloor", ProductsKeys.PRICE_MIN);

    public final Prop<Integer> priceCeiling = prop("priceCeiling", ProductsKeys.PRICE_MAX);

    /** The stock filter in force; {@code null}: every product. */
    public final Prop<StockFilter> stock = prop("stock");

    /** The stock filters, in their order. */
    public final Prop<List<StockFilter>> stockFilters = prop("stockFilters", List.of(StockFilter.values()));

    /** The categories, for the tree. */
    public final Prop<List<CategoryOption>> categories = prop("categories", List.of());

    /** The tags in use, for the cloud, the most used first. */
    public final Prop<List<TagOption>> tags = prop("tags", List.of());

    /** Each stock filter's products under the other filters; empty before the facets. */
    public final Prop<List<StockCount>> stockCounts = prop("stockCounts", List.of());

    /** The price ranges, as quick picks. */
    public final Prop<List<PriceBucket>> priceBuckets = prop("priceBuckets", List.of());

    /** The page, from 1. */
    public final Prop<Integer> page = prop("page", 1);

    /** Rows per page. */
    public final Prop<Integer> pageSize = prop("pageSize", ProductsKeys.PAGE_SIZES.get(0));

    /** The page sizes offered. */
    public final Prop<List<Integer>> pageSizes = prop("pageSizes", ProductsKeys.PAGE_SIZES);

    /** The order in force: {@code field:asc} or {@code field:desc} terms; empty: by name. */
    public final Prop<List<SortTerm<ProductSort>>> sort = prop("sort", List.of());

    public final Prop<List<Row>> rows = prop("rows", List.of());

    /** How many products the filters select. */
    public final Prop<Integer> total = prop("total", 0);

    /** The unit whose stock the grid shows. */
    public final Prop<String> unitName = prop("unitName", "");

    /** The user changes the catalog (a manager). */
    public final Prop<Boolean> canWrite = prop("canWrite", false);

    public final Prop<Boolean> loading = prop("loading", false);

    /** Why the page did not come; the view offers to try again. */
    public final ErrorProp<Message> error = errorProp("error");

    /** A category, and its descendants; none, or 0, for every one. */
    public final EventOf<Long> onCategory = eventOf(1, FormParam.asLong("p.categoryId"));

    /** A tag in or out of the filter. */
    public final EventOf<String> onToggleTag = eventOf(2, FormParam.asString("p.tag"));

    /** A price range, in cents; the whole range, or none, for no filter. */
    public final EventOf2<Integer, Integer> onPriceRange = eventOf2(3, FormParam.asInt("p.min"), FormParam.asInt(
            "p.max"));

    /** A price range of the panel; the one in force again removes it. */
    public final EventOf<Integer> onPriceBucket = eventOf(4, FormParam.asInt("p.index"));

    /** A stock filter; empty for none. */
    public final EventOf<StockFilter> onStock = eventOf(5, FormParam.asEnum("p.stock", StockFilter.class));

    /** Removes a filter in force: search, name, sku, category, price, stock or tag:code. */
    public final EventOf<String> onRemoveFilter = eventOf(6, FormParam.asString("p.filter"));

    public final Event onClearFilters = event(7);

    /** Sorts by the terms, comma-separated ({@code price:desc}), from the first page. */
    public final EventOf<List<SortTerm<ProductSort>>> onSort = eventOf(8,
            FormParam.asSort("p.sort", ProductSort.class));

    /** Goes to a page, from 1. */
    public final EventOf<Integer> onPage = eventOf(9, FormParam.asInt("p.page"));

    /** Rows per page, from the first page. */
    public final EventOf<Integer> onPageSize = eventOf(10, FormParam.asInt("p.size"));

    /** Opens a product's record. */
    public final EventOf<Long> onOpen = eventOf(11, FormParam.asLong("p.productId"));

    /** A new product's record. */
    public final Event onNew = event(12);

    /** Imports a spreadsheet, in a dialog. */
    public final Event onImport = event(13);

    /** Reads the page and the catalog's tables again. */
    public final Event onRefresh = event(14);

    /** The category model's editor, the category in force in focus. */
    public final Event onCategories = event(15);

    /** A product of the page */
    public static final class Row {

        public Long id;

        public String sku;

        /** In the user's language */
        public String name;

        public String categoryName;

        /** The names from the root to its category */
        public List<String> categoryPath;

        public String supplierName;

        /** In cents */
        public Integer price;

        /** At the unit worked in */
        public Integer stock;

        /** OK, LOW or OUT_OF_STOCK */
        public StockStatus stockStatus;

        public Boolean active;

        public List<String> tags;

        public Row() {
        }

        public Row(Long id, String sku, String name, String categoryName, List<String> categoryPath,
                String supplierName, Integer price, Integer stock, StockStatus stockStatus, Boolean active,
                List<String> tags) {
            this.id = id;
            this.sku = sku;
            this.name = name;
            this.categoryName = categoryName;
            this.categoryPath = categoryPath;
            this.supplierName = supplierName;
            this.price = price;
            this.stock = stock;
            this.stockStatus = stockStatus;
            this.active = active;
            this.tags = tags;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Row that && Objects.equals(this.id, that.id) && Objects.equals(this.sku, that.sku)
                    && Objects.equals(this.name, that.name) && Objects.equals(this.categoryName, that.categoryName)
                    && Objects.equals(this.categoryPath, that.categoryPath)
                    && Objects.equals(this.supplierName, that.supplierName) && Objects.equals(this.price, that.price)
                    && Objects.equals(this.stock, that.stock) && Objects.equals(this.stockStatus, that.stockStatus)
                    && Objects.equals(this.active, that.active) && Objects.equals(this.tags, that.tags);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.id, this.sku, this.name, this.categoryName, this.categoryPath, this.supplierName,
                    this.price, this.stock, this.stockStatus, this.active, this.tags);
        }
    }

    /** A category of the panel's tree */
    public static final class CategoryOption {

        public Long id;

        /** {@code null} for a root */
        public Long parentId;

        public String name;

        /** Its products and its descendants', under the other filters once the facets came */
        public Integer count;

        public CategoryOption() {
        }

        public CategoryOption(Long id, Long parentId, String name, Integer count) {
            this.id = id;
            this.parentId = parentId;
            this.name = name;
            this.count = count;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof CategoryOption that && Objects.equals(this.id, that.id)
                    && Objects.equals(this.parentId, that.parentId) && Objects.equals(this.name, that.name)
                    && Objects.equals(this.count, that.count);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.id, this.parentId, this.name, this.count);
        }
    }

    /** A tag of the panel's cloud */
    public static final class TagOption {

        /** Its code (the view words it) */
        public String tag;

        /** Its products, under the other filters once the facets came */
        public Integer count;

        /** In the filter */
        public Boolean selected;

        /** No product under the other filters: only removable, when selected */
        public Boolean empty;

        public TagOption() {
        }

        public TagOption(String tag, Integer count, Boolean selected, Boolean empty) {
            this.tag = tag;
            this.count = count;
            this.selected = selected;
            this.empty = empty;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof TagOption that && Objects.equals(this.tag, that.tag)
                    && Objects.equals(this.count, that.count) && Objects.equals(this.selected, that.selected)
                    && Objects.equals(this.empty, that.empty);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.tag, this.count, this.selected, this.empty);
        }
    }

    /** A stock filter's products under the other filters */
    public static final class StockCount {

        /** OK, LOW, OUT_OF_STOCK or ALERT */
        public StockFilter status;

        public Integer count;

        public StockCount() {
        }

        public StockCount(StockFilter status, Integer count) {
            this.status = status;
            this.count = count;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof StockCount that && Objects.equals(this.status, that.status)
                    && Objects.equals(this.count, that.count);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.status, this.count);
        }
    }

    /** A price range of the panel, a quick pick */
    public static final class PriceBucket {

        /** Its position */
        public Integer index;

        /** In cents */
        public Integer min;

        /** In cents */
        public Integer max;

        /** Its products under the other filters; {@code null} before the facets */
        public Integer count;

        /** It is the price filter */
        public Boolean selected;

        public PriceBucket() {
        }

        public PriceBucket(Integer index, Integer min, Integer max, Integer count, Boolean selected) {
            this.index = index;
            this.min = min;
            this.max = max;
            this.count = count;
            this.selected = selected;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof PriceBucket that && Objects.equals(this.index, that.index)
                    && Objects.equals(this.min, that.min) && Objects.equals(this.max, that.max)
                    && Objects.equals(this.count, that.count) && Objects.equals(this.selected, that.selected);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.index, this.min, this.max, this.count, this.selected);
        }
    }
}
