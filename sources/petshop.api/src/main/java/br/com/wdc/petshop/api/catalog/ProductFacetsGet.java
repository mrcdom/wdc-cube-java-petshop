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
import br.com.wdc.petshop.api.catalog.CatalogStructs.StockFilter;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * The facets of the product list under its filters: the total, each category's, tag's, stock filter's and price
 * range's products, each facet counted without its own filter.
 */
public final class ProductFacetsGet implements ApiAction<ProductFacetsGet.Outcome> {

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

    public ProductFacetsGet() {
        this(null, null, null, null, null, null, null, null, null, null, null);
    }

    private ProductFacetsGet(String search, Long unitId, Long categoryId, List<String> tags, Integer priceMin,
            Integer priceMax, StockFilter stock, Boolean active, Long supplierId, String name, String sku) {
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
    }

    /** The words to find, each in the name, the SKU, the EAN or the category, accents and case aside. */
    public ProductFacetsGet withSearch(String search) {
        return new ProductFacetsGet(search, unitId, categoryId, tags, priceMin, priceMax, stock, active, supplierId,
                name, sku);
    }

    public String search() {
        return search;
    }

    /** The unit of the stock shown and filtered; every unit's, summed, when absent. */
    public ProductFacetsGet withUnitId(Long unitId) {
        return new ProductFacetsGet(search, unitId, categoryId, tags, priceMin, priceMax, stock, active, supplierId,
                name, sku);
    }

    public Long unitId() {
        return unitId;
    }

    /** Only the category's and its descendants'. */
    public ProductFacetsGet withCategoryId(Long categoryId) {
        return new ProductFacetsGet(search, unitId, categoryId, tags, priceMin, priceMax, stock, active, supplierId,
                name, sku);
    }

    public Long categoryId() {
        return categoryId;
    }

    /** Only the products with every tag. */
    public ProductFacetsGet withTags(List<String> tags) {
        return new ProductFacetsGet(search, unitId, categoryId, tags, priceMin, priceMax, stock, active, supplierId,
                name, sku);
    }

    public List<String> tags() {
        return tags;
    }

    /** Only from this price, in cents. */
    public ProductFacetsGet withPriceMin(Integer priceMin) {
        return new ProductFacetsGet(search, unitId, categoryId, tags, priceMin, priceMax, stock, active, supplierId,
                name, sku);
    }

    public Integer priceMin() {
        return priceMin;
    }

    /** Only up to this price, in cents. */
    public ProductFacetsGet withPriceMax(Integer priceMax) {
        return new ProductFacetsGet(search, unitId, categoryId, tags, priceMin, priceMax, stock, active, supplierId,
                name, sku);
    }

    public Integer priceMax() {
        return priceMax;
    }

    /** Only those of this stock (ALERT: low or out of stock). */
    public ProductFacetsGet withStock(StockFilter stock) {
        return new ProductFacetsGet(search, unitId, categoryId, tags, priceMin, priceMax, stock, active, supplierId,
                name, sku);
    }

    public StockFilter stock() {
        return stock;
    }

    /** Only the active (true) or the inactive (false); all when absent. */
    public ProductFacetsGet withActive(Boolean active) {
        return new ProductFacetsGet(search, unitId, categoryId, tags, priceMin, priceMax, stock, active, supplierId,
                name, sku);
    }

    public Boolean active() {
        return active;
    }

    /** Only the supplier's products. */
    public ProductFacetsGet withSupplierId(Long supplierId) {
        return new ProductFacetsGet(search, unitId, categoryId, tags, priceMin, priceMax, stock, active, supplierId,
                name, sku);
    }

    public Long supplierId() {
        return supplierId;
    }

    /** Only the products of exactly this name, as it reads in the request's language. */
    public ProductFacetsGet withName(String name) {
        return new ProductFacetsGet(search, unitId, categoryId, tags, priceMin, priceMax, stock, active, supplierId,
                name, sku);
    }

    public String name() {
        return name;
    }

    /** Only the product of exactly this SKU. */
    public ProductFacetsGet withSku(String sku) {
        return new ProductFacetsGet(search, unitId, categoryId, tags, priceMin, priceMax, stock, active, supplierId,
                name, sku);
    }

    public String sku() {
        return sku;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param facets the facets
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(ProductFacets facets, ApiTiming timing) {
    }

    /**
     * What each choice of the list's panel gives, each counted without its own filter
     *
     * @param total the products every filter selects
     * @param categories each category's own products; one with none is absent
     * @param tags each tag's products, the most first; one with none is absent
     * @param stock each stock filter's, in the order of STOCK_FILTERS
     * @param prices each of the PRICE_BUCKETS, in its order
     */
    @Schema(description = "What each choice of the list's panel gives, each counted without its own filter")
    public record ProductFacets(
            @Schema(description = "The products every filter selects") Integer total,
            @Schema(description = "Each category's own products; one with none is absent")
                    List<CategoryCount> categories,
            @Schema(description = "Each tag's products, the most first; one with none is absent") List<TagCount> tags,
            @Schema(description = "Each stock filter's, in the order of STOCK_FILTERS") List<StockCount> stock,
            @Schema(description = "Each of the PRICE_BUCKETS, in its order") List<PriceCount> prices) {

        public static final JsonCodec<ProductFacets> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, ProductFacets value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("total");
                Codecs.INT.write(out, value.total);
                out.name("categories");
                Codecs.listOf(CategoryCount.CODEC).write(out, value.categories);
                out.name("tags");
                Codecs.listOf(TagCount.CODEC).write(out, value.tags);
                out.name("stock");
                Codecs.listOf(StockCount.CODEC).write(out, value.stock);
                out.name("prices");
                Codecs.listOf(PriceCount.CODEC).write(out, value.prices);
                out.endObject();
            }

            @Override
            public ProductFacets read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                Integer total = null;
                List<CategoryCount> categories = List.of();
                List<TagCount> tags = List.of();
                List<StockCount> stock = List.of();
                List<PriceCount> prices = List.of();
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "total" -> total = Codecs.INT.read(in);
                    case "categories" -> categories = Codecs.listOf(CategoryCount.CODEC).read(in);
                    case "tags" -> tags = Codecs.listOf(TagCount.CODEC).read(in);
                    case "stock" -> stock = Codecs.listOf(StockCount.CODEC).read(in);
                    case "prices" -> prices = Codecs.listOf(PriceCount.CODEC).read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new ProductFacets(total, categories, tags, stock, prices);
            }
        };
    }

    /**
     * A category's own products
     *
     * @param id the category
     * @param count its own products, not its descendants'
     */
    @Schema(description = "A category's own products")
    public record CategoryCount(
            @Schema(description = "The category") Long id,
            @Schema(description = "Its own products, not its descendants'") Integer count) {

        public static final JsonCodec<CategoryCount> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, CategoryCount value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("id");
                Codecs.LONG.write(out, value.id);
                out.name("count");
                Codecs.INT.write(out, value.count);
                out.endObject();
            }

            @Override
            public CategoryCount read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                Long id = null;
                Integer count = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "id" -> id = Codecs.LONG.read(in);
                    case "count" -> count = Codecs.INT.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new CategoryCount(id, count);
            }
        };
    }

    /**
     * A tag's products
     *
     * @param tag the tag
     * @param count its products
     */
    @Schema(description = "A tag's products")
    public record TagCount(
            @Schema(description = "The tag") String tag,
            @Schema(description = "Its products") Integer count) {

        public static final JsonCodec<TagCount> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, TagCount value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("tag");
                Codecs.STRING.write(out, value.tag);
                out.name("count");
                Codecs.INT.write(out, value.count);
                out.endObject();
            }

            @Override
            public TagCount read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                String tag = null;
                Integer count = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "tag" -> tag = Codecs.STRING.read(in);
                    case "count" -> count = Codecs.INT.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new TagCount(tag, count);
            }
        };
    }

    /**
     * A stock filter's products
     *
     * @param status the stock
     * @param count its products
     */
    @Schema(description = "A stock filter's products")
    public record StockCount(
            @Schema(description = "The stock") StockFilter status,
            @Schema(description = "Its products") Integer count) {

        public static final JsonCodec<StockCount> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, StockCount value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("status");
                StockFilter.CODEC.write(out, value.status);
                out.name("count");
                Codecs.INT.write(out, value.count);
                out.endObject();
            }

            @Override
            public StockCount read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                StockFilter status = null;
                Integer count = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "status" -> status = StockFilter.CODEC.read(in);
                    case "count" -> count = Codecs.INT.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new StockCount(status, count);
            }
        };
    }

    /**
     * A price range's products
     *
     * @param min from, in cents
     * @param max to, in cents
     * @param count its products
     */
    @Schema(description = "A price range's products")
    public record PriceCount(
            @Schema(description = "From, in cents") Integer min,
            @Schema(description = "To, in cents") Integer max,
            @Schema(description = "Its products") Integer count) {

        public static final JsonCodec<PriceCount> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, PriceCount value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("min");
                Codecs.INT.write(out, value.min);
                out.name("max");
                Codecs.INT.write(out, value.max);
                out.name("count");
                Codecs.INT.write(out, value.count);
                out.endObject();
            }

            @Override
            public PriceCount read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                Integer min = null;
                Integer max = null;
                Integer count = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "min" -> min = Codecs.INT.read(in);
                    case "max" -> max = Codecs.INT.read(in);
                    case "count" -> count = Codecs.INT.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new PriceCount(min, max, count);
            }
        };
    }

    /** {@code GET /products/facets}. */
    public static final class Contract extends ActionContract<ProductFacetsGet, ProductFacets, Outcome> {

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

        private Contract() {
            super(HttpMethod.GET, "/products/facets", "catalog",
                    "The facets of the product list",
                    ActionAnswer.of(ProductFacets.CODEC, ProductFacets.class),
                    CatalogStructs.Error.PRICE_RANGE);
        }

        @Override
        protected void write(ActionRequest request, ProductFacetsGet action) {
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
        }

        @Override
        protected ProductFacetsGet read(ActionRequest request) {
            return new ProductFacetsGet()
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
                    .withSku(request.get(this.sku));
        }

        @Override
        protected Outcome outcome(ApiReply<ProductFacets> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
