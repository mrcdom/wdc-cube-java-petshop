package br.com.wdc.petshop.api.catalog;

import java.util.List;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionParam;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.Codecs;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.framework.api.JsonCodec;
import br.com.wdc.framework.api.ParamType;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectInput;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectOutput;
import br.com.wdc.petshop.api.catalog.CatalogStructs.ProductRow;
import br.com.wdc.petshop.api.catalog.CatalogStructs.StockFilter;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * A page of products: those the filters select, with their stock at a unit or at every unit, in the order asked (by
 * name when none is).
 */
public final class ProductQuery implements ApiAction<ProductQuery.Outcome> {

    /** How many rows a page has when the request does not say. */
    public static final int DEFAULT_SIZE = 25;

    /** The most rows a page has. */
    public static final int MAX_SIZE = 100;

    /** The fields the list sorts by. */
    public static final List<String> SORT_FIELDS = List.of("id", "sku", "name", "categoryName", "price", "cost",
            "stock",
            "supplierName", "active");

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final String search;

    private final Long unitId;

    private final Long categoryId;

    private final List<String> tags;

    private final Integer priceMin;

    private final Integer priceMax;

    private final StockFilter stock;

    private final Boolean active;

    private final Long supplierId;

    private final String name;

    private final String sku;

    private final List<String> sort;

    private final Integer page;

    private final Integer size;

    public ProductQuery() {
        this(null, null, null, null, null, null, null, null, null, null, null, null, null, null);
    }

    private ProductQuery(String search, Long unitId, Long categoryId, List<String> tags, Integer priceMin,
            Integer priceMax, StockFilter stock, Boolean active, Long supplierId, String name, String sku,
                    List<String> sort, Integer page, Integer size) {
        this.search = search;
        this.unitId = unitId;
        this.categoryId = categoryId;
        this.tags = tags;
        this.priceMin = priceMin;
        this.priceMax = priceMax;
        this.stock = stock;
        this.active = active;
        this.supplierId = supplierId;
        this.name = name;
        this.sku = sku;
        this.sort = sort;
        this.page = page;
        this.size = size;
    }

    /** The words to find, each in the name, the SKU, the EAN or the category, accents and case aside. */
    public ProductQuery withSearch(String search) {
        return new ProductQuery(search, unitId, categoryId, tags, priceMin, priceMax, stock, active, supplierId, name,
                sku, sort, page, size);
    }

    public String search() {
        return search;
    }

    /** The unit of the stock shown and filtered; every unit's, summed, when absent. */
    public ProductQuery withUnitId(Long unitId) {
        return new ProductQuery(search, unitId, categoryId, tags, priceMin, priceMax, stock, active, supplierId, name,
                sku, sort, page, size);
    }

    public Long unitId() {
        return unitId;
    }

    /** Only the category's and its descendants'. */
    public ProductQuery withCategoryId(Long categoryId) {
        return new ProductQuery(search, unitId, categoryId, tags, priceMin, priceMax, stock, active, supplierId, name,
                sku, sort, page, size);
    }

    public Long categoryId() {
        return categoryId;
    }

    /** Only the products with every tag. */
    public ProductQuery withTags(List<String> tags) {
        return new ProductQuery(search, unitId, categoryId, tags, priceMin, priceMax, stock, active, supplierId, name,
                sku, sort, page, size);
    }

    public List<String> tags() {
        return tags;
    }

    /** Only from this price, in cents. */
    public ProductQuery withPriceMin(Integer priceMin) {
        return new ProductQuery(search, unitId, categoryId, tags, priceMin, priceMax, stock, active, supplierId, name,
                sku, sort, page, size);
    }

    public Integer priceMin() {
        return priceMin;
    }

    /** Only up to this price, in cents. */
    public ProductQuery withPriceMax(Integer priceMax) {
        return new ProductQuery(search, unitId, categoryId, tags, priceMin, priceMax, stock, active, supplierId, name,
                sku, sort, page, size);
    }

    public Integer priceMax() {
        return priceMax;
    }

    /** Only those of this stock (ALERT: low or out of stock). */
    public ProductQuery withStock(StockFilter stock) {
        return new ProductQuery(search, unitId, categoryId, tags, priceMin, priceMax, stock, active, supplierId, name,
                sku, sort, page, size);
    }

    public StockFilter stock() {
        return stock;
    }

    /** Only the active (true) or the inactive (false); all when absent. */
    public ProductQuery withActive(Boolean active) {
        return new ProductQuery(search, unitId, categoryId, tags, priceMin, priceMax, stock, active, supplierId, name,
                sku, sort, page, size);
    }

    public Boolean active() {
        return active;
    }

    /** Only the supplier's products. */
    public ProductQuery withSupplierId(Long supplierId) {
        return new ProductQuery(search, unitId, categoryId, tags, priceMin, priceMax, stock, active, supplierId, name,
                sku, sort, page, size);
    }

    public Long supplierId() {
        return supplierId;
    }

    /** Only the products of exactly this name, as it reads in the request's language. */
    public ProductQuery withName(String name) {
        return new ProductQuery(search, unitId, categoryId, tags, priceMin, priceMax, stock, active, supplierId, name,
                sku, sort, page, size);
    }

    public String name() {
        return name;
    }

    /** Only the product of exactly this SKU. */
    public ProductQuery withSku(String sku) {
        return new ProductQuery(search, unitId, categoryId, tags, priceMin, priceMax, stock, active, supplierId, name,
                sku, sort, page, size);
    }

    public String sku() {
        return sku;
    }

    /** The order, each term field:asc or field:desc, the fields of SORT_FIELDS. */
    public ProductQuery withSort(List<String> sort) {
        return new ProductQuery(search, unitId, categoryId, tags, priceMin, priceMax, stock, active, supplierId, name,
                sku, sort, page, size);
    }

    public List<String> sort() {
        return sort;
    }

    /** The page, from 0; past the last, the last; 0 when absent. */
    public ProductQuery withPage(Integer page) {
        return new ProductQuery(search, unitId, categoryId, tags, priceMin, priceMax, stock, active, supplierId, name,
                sku, sort, page, size);
    }

    public Integer page() {
        return page;
    }

    /** How many products a page has, 1 to 100; 25 when absent. */
    public ProductQuery withSize(Integer size) {
        return new ProductQuery(search, unitId, categoryId, tags, priceMin, priceMax, stock, active, supplierId, name,
                sku, sort, page, size);
    }

    public Integer size() {
        return size;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param page the page of products
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(ProductPage page, ApiTiming timing) {
    }

    /**
     * A page of products
     *
     * @param items the products of the page
     * @param page the page, from 0
     * @param totalPages how many pages there are
     * @param totalItems how many products there are
     */
    @Schema(description = "A page of products")
    public record ProductPage(
            @Schema(description = "The products of the page") List<ProductRow> items,
            @Schema(description = "The page, from 0") Integer page,
            @Schema(description = "How many pages there are") Integer totalPages,
            @Schema(description = "How many products there are") Integer totalItems) {

        public static final JsonCodec<ProductPage> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, ProductPage value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("items");
                Codecs.listOf(ProductRow.CODEC).write(out, value.items);
                out.name("page");
                Codecs.INT.write(out, value.page);
                out.name("totalPages");
                Codecs.INT.write(out, value.totalPages);
                out.name("totalItems");
                Codecs.INT.write(out, value.totalItems);
                out.endObject();
            }

            @Override
            public ProductPage read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                List<ProductRow> items = List.of();
                Integer page = null;
                Integer totalPages = null;
                Integer totalItems = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "items" -> items = Codecs.listOf(ProductRow.CODEC).read(in);
                    case "page" -> page = Codecs.INT.read(in);
                    case "totalPages" -> totalPages = Codecs.INT.read(in);
                    case "totalItems" -> totalItems = Codecs.INT.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new ProductPage(items, page, totalPages, totalItems);
            }
        };
    }

    /** {@code GET /products}. */
    public static final class Contract extends ActionContract<ProductQuery, ProductPage, Outcome> {

        private final ActionParam<String> search = query("q", ParamType.STRING,
                "The words to find, each in the name, the SKU, the EAN or the category, accents and case aside");
        private final ActionParam<Long> unitId = query("unit", ParamType.LONG,
                "The unit of the stock shown and filtered; every unit's, summed, when absent").atLeast(1);
        private final ActionParam<Long> categoryId = query("category", ParamType.LONG,
                "Only the category's and its descendants'").atLeast(1);
        private final ActionParam<List<String>> tags = queryList("tags", ParamType.STRING,
                "Only the products with every tag");
        private final ActionParam<Integer> priceMin = query("priceMin", ParamType.INT,
                "Only from this price, in cents").atLeast(0);
        private final ActionParam<Integer> priceMax = query("priceMax", ParamType.INT,
                "Only up to this price, in cents").atLeast(0);
        private final ActionParam<StockFilter> stock = query("stock", StockFilter.PARAM,
                "Only those of this stock (ALERT: low or out of stock)");
        private final ActionParam<Boolean> active = query("active", ParamType.BOOLEAN,
                "Only the active (true) or the inactive (false); all when absent");
        private final ActionParam<Long> supplierId = query("supplier", ParamType.LONG,
                "Only the supplier's products").atLeast(1);
        private final ActionParam<String> name = query("name", ParamType.STRING,
                "Only the products of exactly this name, as it reads in the request's language");
        private final ActionParam<String> sku = query("sku", ParamType.STRING, "Only the product of exactly this SKU");
        private final ActionParam<List<String>> sort = queryList("sort", ParamType.STRING,
                "The order, each term field:asc or field:desc, the fields of SORT_FIELDS");
        private final ActionParam<Integer> page = query("page", ParamType.INT,
                "The page, from 0; past the last, the last; 0 when absent").atLeast(0);
        private final ActionParam<Integer> size = query("size", ParamType.INT,
                "How many products a page has, 1 to 100; 25 when absent")
                .atLeast(1)
                .atMost(MAX_SIZE);

        private Contract() {
            super(HttpMethod.GET, "/products", "catalog",
                    "A page of products, with the filters",
                    ActionAnswer.of(ProductPage.CODEC, ProductPage.class),
                    CatalogStructs.Error.PRICE_RANGE);
        }

        @Override
        protected void write(ActionRequest request, ProductQuery action) {
            request.set(this.search, action.search());
            request.set(this.unitId, action.unitId());
            request.set(this.categoryId, action.categoryId());
            request.set(this.tags, action.tags());
            request.set(this.priceMin, action.priceMin());
            request.set(this.priceMax, action.priceMax());
            request.set(this.stock, action.stock());
            request.set(this.active, action.active());
            request.set(this.supplierId, action.supplierId());
            request.set(this.name, action.name());
            request.set(this.sku, action.sku());
            request.set(this.sort, action.sort());
            request.set(this.page, action.page());
            request.set(this.size, action.size());
        }

        @Override
        protected ProductQuery read(ActionRequest request) {
            return new ProductQuery()
                    .withSearch(request.get(this.search))
                    .withUnitId(request.get(this.unitId))
                    .withCategoryId(request.get(this.categoryId))
                    .withTags(request.get(this.tags))
                    .withPriceMin(request.get(this.priceMin))
                    .withPriceMax(request.get(this.priceMax))
                    .withStock(request.get(this.stock))
                    .withActive(request.get(this.active))
                    .withSupplierId(request.get(this.supplierId))
                    .withName(request.get(this.name))
                    .withSku(request.get(this.sku))
                    .withSort(request.get(this.sort))
                    .withPage(request.get(this.page))
                    .withSize(request.get(this.size));
        }

        @Override
        protected Outcome outcome(ApiReply<ProductPage> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
