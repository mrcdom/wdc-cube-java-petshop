package br.com.wdc.petshop.presentation.presenter.restricted.products.list;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import br.com.wdc.framework.commons.lang.SortTerm;
import br.com.wdc.framework.commons.util.PageCount;
import br.com.wdc.framework.cube.AbstractCubePresenter;
import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.Delivery;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.petshop.api.catalog.CatalogStructs;
import br.com.wdc.petshop.api.catalog.CatalogStructs.ProductRow;
import br.com.wdc.petshop.api.catalog.CatalogStructs.ProductSort;
import br.com.wdc.petshop.api.catalog.CatalogStructs.StockFilter;
import br.com.wdc.petshop.api.catalog.ProductFacetsGet;
import br.com.wdc.petshop.api.catalog.ProductFacetsGet.ProductFacets;
import br.com.wdc.petshop.api.catalog.ProductQuery;
import br.com.wdc.petshop.api.catalog.ProductQuery.ProductPage;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedPresenter;
import br.com.wdc.petshop.presentation.presenter.restricted.products.ProductsKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.products.ProductsPresenter;
import br.com.wdc.petshop.presentation.presenter.restricted.products.ProductsPresenter.Lookups;
import br.com.wdc.petshop.presentation.presenter.restricted.products.ProductsWhere;
import br.com.wdc.petshop.presentation.presenter.restricted.products.categories.ProductCategoriesKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.products.detail.ProductDetailKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.products.list.ProductListScope.CategoryOption;
import br.com.wdc.petshop.presentation.presenter.restricted.products.list.ProductListScope.PriceBucket;
import br.com.wdc.petshop.presentation.presenter.restricted.products.list.ProductListScope.Row;
import br.com.wdc.petshop.presentation.presenter.restricted.products.list.ProductListScope.StockCount;
import br.com.wdc.petshop.presentation.presenter.restricted.products.list.ProductListScope.TagOption;
import br.com.wdc.petshop.presentation.presenter.restricted.products.list.importing.ProductImportKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.products.list.search.ProductSearchBoxPresenter;
import br.com.wdc.petshop.presentation.presenter.restricted.products.list.search.ProductSearchBoxPresenter.Filters;
import br.com.wdc.petshop.presentation.presenter.restricted.stock.StockPresenter;

/**
 * The products' list. The filters, the page and the order are the section's ({@link ProductsPresenter}): the list
 * changes them, hands them back to it and the address follows. Beside the page, the panel's counts (the facets: each
 * choice's products under the other filters), asked only when the filters change; their failure drops them, never the
 * page. The search box is a child ({@link ProductSearchBoxPresenter}), which applies the words or a suggestion chosen.
 * The page shows the stock of the unit worked in.
 */
public class ProductListPresenter extends AbstractCubePresenter<PetshopApplication, ProductListScope> {

    private final ProductSearchBoxPresenter searchBox;

    private ProductsPresenter concept;

    private RestrictedPresenter shell;

    /** What the page at hand (or on its way) is for. */
    private final Prop<Signature> loadedFor = state("loadedFor");

    /** What the facets at hand (or on their way) are for. */
    private final Prop<Signature> facetsFor = state("facetsFor");

    /** The catalog's tables, once they came. */
    private Lookups lookups;

    /** The facets at hand; {@code null} before the first, or after a failure. */
    private ProductFacets facetsHeld;

    /** The rows of the page at hand, which the record opens with before its product comes. */
    private List<ProductRow> rawRows = List.of();

    private record Signature(ProductsWhere where, Long unitId) {
    }

    private record Loaded(Signature signature, ProductPage page) {
    }

    private record Faceted(Signature signature, ProductFacets facets) {
    }

    private final Delivery<Loaded> load = this.<Loaded>delivery(this::loaded, this::loadFailed);

    private final Delivery<Faceted> facets = this.<Faceted>delivery(this::facetsLoaded, this::facetsFailed)
            .complementary();

    private final Delivery<Lookups> lookupsLoad = this.<Lookups>delivery(this::lookupsLoaded, this::lookupsFailed)
            .complementary();

    public ProductListPresenter(PetshopApplication app) {
        super(app, new ProductListScope());
        this.searchBox = new ProductSearchBoxPresenter(this, this::onApplySearch, this::suggestFilters);
        var s = this.scope;
        s.searchBox.set(this.searchBox.scope);
        s.onCategory.bind(this::onCategory);
        s.onToggleTag.bind(this::onToggleTag);
        s.onPriceRange.bind(this::onPriceRange);
        s.onPriceBucket.bind(this::onPriceBucket);
        s.onStock.bind(this::onStock);
        s.onRemoveFilter.bind(this::onRemoveFilter);
        s.onClearFilters.bind(this::onClearFilters);
        s.onSort.bind(this::onSort);
        s.onPage.bind(this::onPage);
        s.onPageSize.bind(this::onPageSize);
        s.onOpen.bind(this::onOpen);
        s.onNew.bind(this::onNew);
        s.onImport.bind(this::onImport);
        s.onRefresh.bind(this::onRefresh);
        s.onCategories.bind(this::onCategories);
    }

    @Override
    public boolean applyParameters(CubeIntent intent, boolean initialization, boolean deepest) {
        var keys = new ProductListKeys(this.app, intent);
        this.concept = keys.concept();
        this.shell = keys.shell();
        if (initialization) {
            var profile = this.app.getProfile();
            this.scope.canWrite.set(profile != null && CatalogStructs.WRITERS.contains(profile.profile()));
        }
        this.scope.unitName.set(StockPresenter.unitNameOf(this.app, this.shell.unitId()));
        show(this.concept.where());
        keys.showInParent(this.scope);
        if (!deepest) {
            keys.withOwner(this);
        }
        if (initialization) {
            this.lookupsLoad.start(() -> this.concept.lookups());
        }
        // the same list as the one at hand: the import over it opened or closed
        var signature = signature();
        if (!signature.equals(this.loadedFor.get())) {
            reload(signature);
        }
        return true;
    }

    /** The catalog changed (an import): the page, the facets and the tables are read again. */
    public void refresh() {
        this.concept.forget();
        this.facetsFor.set(null);
        this.lookupsLoad.start(() -> this.concept.lookups());
        reload(signature());
    }

    // :: Events

    private void onApplySearch(String search, String name, String sku) {
        var where = where();
        if (!Objects.equals(search, where.search()) || !Objects.equals(name, where.name()) || !Objects.equals(sku,
                where.sku())) {
            moveTo(where.filtered(search, name, sku, where.category(), where.tags(), where.priceMin(), where
                    .priceMax(), where.stock()));
        }
    }

    private Filters suggestFilters() {
        var where = where();
        return new Filters(this.shell == null ? null : this.shell.unitId(), where.category(), where.tags(), where
                .priceMin(), where.priceMax(), where.stock());
    }

    private void onCategory(Long categoryId) {
        var chosen = categoryId == null || categoryId <= 0 ? null : categoryId;
        var where = where();
        if (!Objects.equals(chosen, where.category())) {
            moveTo(where.filtered(where.search(), where.name(), where.sku(), chosen, where.tags(), where.priceMin(),
                    where.priceMax(), where.stock()));
        }
    }

    private void onToggleTag(String tag) {
        if (tag == null || tag.isBlank()) {
            return;
        }
        var where = where();
        var tags = new ArrayList<>(where.tags());
        if (!tags.remove(tag)) {
            if (tags.size() >= ProductsKeys.MAX_TAGS || ProductsKeys.tagsOf(tag)
                    .isEmpty()) {
                return;
            }
            tags.add(tag);
        }
        moveTo(where.filtered(where.search(), where.name(), where.sku(), where.category(), tags, where.priceMin(),
                where.priceMax(), where.stock()));
    }

    private void onPriceRange(Integer min, Integer max) {
        var range = ProductsKeys.clamp(min, max);
        var where = where();
        var low = range == null ? null : range.min();
        var high = range == null ? null : range.max();
        if (!Objects.equals(low, where.priceMin()) || !Objects.equals(high, where.priceMax())) {
            moveTo(where.filtered(where.search(), where.name(), where.sku(), where.category(), where.tags(), low,
                    high, where.stock()));
        }
    }

    /** A price range of the panel; the one in force again: no price filter. */
    private void onPriceBucket(Integer index) {
        if (index == null || index < 0 || index >= CatalogStructs.PRICE_BUCKETS.size()) {
            return;
        }
        var bucket = CatalogStructs.PRICE_BUCKETS.get(index);
        var where = where();
        if (Objects.equals(where.priceMin(), bucket.min()) && Objects.equals(where.priceMax(), bucket.max())) {
            onPriceRange(null, null);
        } else {
            onPriceRange(bucket.min(), bucket.max());
        }
    }

    private void onStock(StockFilter stock) {
        var where = where();
        if (stock != where.stock()) {
            moveTo(where.filtered(where.search(), where.name(), where.sku(), where.category(), where.tags(), where
                    .priceMin(), where.priceMax(), stock));
        }
    }

    private void onRemoveFilter(String filter) {
        var w = where();
        if (filter == null) {
            return;
        }
        var next = switch (filter) {
        case "search" -> w.filtered(null, w.name(), w.sku(), w.category(), w.tags(), w.priceMin(), w.priceMax(), w
                .stock());
        case "name" -> w.filtered(w.search(), null, w.sku(), w.category(), w.tags(), w.priceMin(), w.priceMax(), w
                .stock());
        case "sku" -> w.filtered(w.search(), w.name(), null, w.category(), w.tags(), w.priceMin(), w.priceMax(), w
                .stock());
        case "category" -> w.filtered(w.search(), w.name(), w.sku(), null, w.tags(), w.priceMin(), w.priceMax(), w
                .stock());
        case "price" -> w.filtered(w.search(), w.name(), w.sku(), w.category(), w.tags(), null, null, w.stock());
        case "stock" -> w.filtered(w.search(), w.name(), w.sku(), w.category(), w.tags(), w.priceMin(), w.priceMax(),
                null);
        default -> filter.startsWith("tag:") ? w.filtered(w.search(), w.name(), w.sku(), w.category(), w.tags()
                .stream()
                .filter(tag -> !tag.equals(filter.substring(4)))
                .toList(), w.priceMin(), w.priceMax(), w.stock()) : null;
        };
        if (next != null && !next.equals(w)) {
            moveTo(next);
        }
    }

    private void onClearFilters() {
        var where = where();
        if (where.isFiltered()) {
            moveTo(where.filtered(null, null, null, null, List.of(), null, null, null));
        }
    }

    /** A new order goes back to the first page. */
    private void onSort(List<SortTerm<ProductSort>> terms) {
        var sort = ProductsKeys.sortOf(terms);
        var w = where();
        if (!sort.equals(w.sort())) {
            moveTo(new ProductsWhere(w.search(), w.name(), w.sku(), w.category(), w.tags(), w.priceMin(), w.priceMax(),
                    w.stock(), 1, w.size(), sort));
        }
    }

    private void onPage(Integer page) {
        var where = where();
        var to = new PageCount(this.scope.total.get(), where.size()).clamp(page == null ? 1 : page);
        if (to != where.page()) {
            moveTo(where.onPage(to));
        }
    }

    private void onPageSize(Integer size) {
        var w = where();
        if (size != null && ProductsKeys.PAGE_SIZES.contains(size) && size != w.size()) {
            moveTo(new ProductsWhere(w.search(), w.name(), w.sku(), w.category(), w.tags(), w.priceMin(), w.priceMax(),
                    w.stock(), 1, size, w.sort()));
        }
    }

    /** From the state: the record goes back to the list as it is. */
    private void onOpen(Long productId) {
        var row = this.rawRows.stream()
                .filter(each -> Objects.equals(each.id(), productId))
                .findFirst()
                .orElse(null);
        if (row != null) {
            new ProductDetailKeys(this.app).withProduct(productId)
                    .withRow(row)
                    .flip();
        }
    }

    private void onNew() {
        if (Boolean.TRUE.equals(this.scope.canWrite.get())) {
            new ProductDetailKeys(this.app).withProduct(null)
                    .flip();
        }
    }

    private void onImport() {
        if (Boolean.TRUE.equals(this.scope.canWrite.get())) {
            new ProductImportKeys(this.app).flip();
        }
    }

    private void onRefresh() {
        refresh();
    }

    private void onCategories() {
        new ProductCategoriesKeys(this.app).withFocus(where().category())
                .flip();
    }

    // :: State

    private ProductsWhere where() {
        return this.concept.where();
    }

    private Signature signature() {
        return new Signature(where(), this.shell == null ? null : this.shell.unitId());
    }

    private void show(ProductsWhere where) {
        var s = this.scope;
        // the words searched, else the exact name or SKU chosen
        this.searchBox.show(Objects.requireNonNullElse(where.search(), Objects.requireNonNullElse(where.name(),
                Objects.requireNonNullElse(where.sku(), ""))));
        s.search.set(where.search());
        s.name.set(where.name());
        s.sku.set(where.sku());
        s.category.set(where.category());
        s.selectedTags.set(where.tags());
        s.priceMin.set(where.priceMin());
        s.priceMax.set(where.priceMax());
        s.stock.set(where.stock());
        s.page.set(where.page());
        s.pageSize.set(where.size());
        s.sort.set(where.sort());
        showPanel();
    }

    /** The same place: the state, handed back to the section (the address follows the action), and the new page. */
    private void moveTo(ProductsWhere where) {
        this.concept.moveTo(where);
        show(where);
        reload(signature());
    }

    // :: Loading

    private void reload(Signature signature) {
        reloadFacets(signature);
        this.loadedFor.set(signature);
        this.scope.loading.set(true);
        var where = signature.where();
        this.load.start(() -> new Loaded(signature, this.app.actions()
                .run(new ProductQuery()
                        .withUnitId(signature.unitId())
                        .withSearch(where.search())
                        .withName(where.name())
                        .withSku(where.sku())
                        .withCategoryId(where.category())
                        .withTags(where.tags())
                        .withPriceMin(where.priceMin())
                        .withPriceMax(where.priceMax())
                        .withStock(where.stock())
                        .withSort(where.sort())
                        .withPage(where.page() - 1)
                        .withSize(where.size()))
                .page()));
    }

    /** The facets of the filters, unless those are at hand or on their way. */
    private void reloadFacets(Signature signature) {
        var filters = new Signature(signature.where()
                .filters(), signature.unitId());
        if (filters.equals(this.facetsFor.get())) {
            return;
        }
        this.facetsFor.set(filters);
        var where = signature.where();
        this.facets.start(() -> new Faceted(filters, this.app.actions()
                .run(new ProductFacetsGet()
                        .withUnitId(signature.unitId())
                        .withSearch(where.search())
                        .withName(where.name())
                        .withSku(where.sku())
                        .withCategoryId(where.category())
                        .withTags(where.tags())
                        .withPriceMin(where.priceMin())
                        .withPriceMax(where.priceMax())
                        .withStock(where.stock()))
                .facets()));
    }

    private void loaded(Loaded loaded) {
        var s = this.scope;
        var page = loaded.page();
        s.loading.set(false);
        s.error.clear();
        s.total.set(page.totalItems());
        // past the last page the actions answer the last: the list follows, and the address is set right in place
        var served = page.page() + 1;
        if (served != loaded.signature()
                .where()
                .page() && page.totalItems() > 0) {
            var where = loaded.signature()
                    .where()
                    .onPage(served);
            s.page.set(served);
            this.concept.moveTo(where);
            this.loadedFor.set(signature());
            this.app.replaceHistoryEntry();
        }
        this.rawRows = page.items();
        s.rows.set(page.items()
                .stream()
                .map(product -> new Row(product.id(), product.sku(), product.name(), product.categoryName(), product
                        .categoryPath(), product.supplierName(), product.price(), product.stock(),
                        product
                                .stockStatus(),
                        product.active(), product.tags()))
                .toList());
    }

    private void loadFailed(Exception caught) {
        this.loadedFor.set(null);
        this.scope.loading.set(false);
        this.scope.error.set(1, Messages.productsListLoadFailed());
    }

    private void facetsLoaded(Faceted faceted) {
        this.facetsHeld = faceted.facets();
        showPanel();
    }

    private void facetsFailed(Exception caught) {
        // the panel shows the catalog's counts; the page goes on
        this.facetsFor.set(null);
        this.facetsHeld = null;
        showPanel();
    }

    private void lookupsLoaded(Lookups lookups) {
        this.lookups = lookups;
        showPanel();
    }

    private void lookupsFailed(Exception caught) {
        this.scope.error.set(2, Messages.productsListLookupsFailed());
    }

    /** The tree, the cloud, the stock filters and the price ranges, with the facets' counts (the catalog's before). */
    private void showPanel() {
        var s = this.scope;
        var where = where();
        var held = this.facetsHeld;
        if (this.lookups != null) {
            showLookups(held, where);
        }
        s.stockCounts.set(held == null ? List.of()
                : held.stock()
                        .stream()
                        .map(count -> new StockCount(count.status(), count.count()))
                        .toList());
        s.priceBuckets.set(bucketsOf(held, where));
    }

    /** The categories and the tags, with the counts of the products the list has (else of the whole catalog). */
    private void showLookups(ProductFacets held, ProductsWhere where) {
        var s = this.scope;
        var own = new HashMap<Long, Integer>();
        if (held != null) {
            held.categories()
                    .forEach(count -> own.put(count.id(), count.count()));
        }
        var totals = held == null ? null : withDescendants(this.lookups.categories(), own);
        s.categories.set(this.lookups.categories()
                .stream()
                .map(category -> new CategoryOption(category.id(), category.parentId(), category.name(),
                        totals == null ? category.productCount() : totals.getOrDefault(category.id(), 0)))
                .toList());
        var tagCounts = new HashMap<String, Integer>();
        if (held != null) {
            held.tags()
                    .forEach(count -> tagCounts.put(count.tag(), count.count()));
        }
        s.tags.set(this.lookups.tags()
                .stream()
                .map(tag -> {
                    var count = held == null ? tag.count() : tagCounts.getOrDefault(tag.tag(), 0);
                    return new TagOption(tag.tag(), count, where.tags()
                            .contains(tag.tag()), count == 0);
                })
                .toList());
    }

    /** The price ranges, each with its count of the list's products and whether it is the one chosen. */
    private static List<PriceBucket> bucketsOf(ProductFacets held, ProductsWhere where) {
        var buckets = new ArrayList<PriceBucket>();
        for (var i = 0; i < CatalogStructs.PRICE_BUCKETS.size(); i++) {
            var bucket = CatalogStructs.PRICE_BUCKETS.get(i);
            buckets.add(new PriceBucket(i, bucket.min(), bucket.max(), held == null ? null
                    : held.prices()
                            .get(i)
                            .count(),
                    Objects.equals(where.priceMin(), bucket.min()) && Objects.equals(where.priceMax(), bucket
                            .max())));
        }
        return List.copyOf(buckets);
    }

    /** Each category's products with its descendants', from each one's own; a cycle counts once on each path. */
    static Map<Long, Integer> withDescendants(List<CatalogStructs.CategoryRow> categories, Map<Long, Integer> own) {
        var parentOf = new HashMap<Long, Long>();
        var totals = new HashMap<Long, Integer>();
        for (var category : categories) {
            parentOf.put(category.id(), category.parentId());
            totals.put(category.id(), 0);
        }
        for (var entry : own.entrySet()) {
            var seen = new HashSet<Long>();
            for (var at = entry.getKey(); at != null && seen.add(at); at = parentOf.get(at)) {
                totals.computeIfPresent(at, (_, sum) -> sum + entry.getValue());
            }
        }
        return totals;
    }
}
