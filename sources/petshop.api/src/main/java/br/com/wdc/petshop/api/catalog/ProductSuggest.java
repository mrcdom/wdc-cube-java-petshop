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
 * What the product search box suggests for a text: the names and SKUs that start with it, then those that have it
 * elsewhere, accents and case aside, each with its products under the list's other filters; at most SUGGESTIONS_MAX.
 */
public final class ProductSuggest implements ApiAction<ProductSuggest.Outcome> {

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

    public ProductSuggest() {
        this(null, null, null, null, null, null, null, null, null);
    }

    private ProductSuggest(String search, Long unitId, Long categoryId, List<String> tags, Integer priceMin,
            Integer priceMax, StockFilter stock, Boolean active, Long supplierId) {
        this.search = search;
        this.unitId = unitId;
        this.categoryId = categoryId;
        this.tags = tags;
        this.priceMin = priceMin;
        this.priceMax = priceMax;
        this.stock = stock;
        this.active = active;
        this.supplierId = supplierId;
    }

    /** The words to find, each in the name, the SKU, the EAN or the category, accents and case aside. */
    public ProductSuggest withSearch(String search) {
        return new ProductSuggest(search, unitId, categoryId, tags, priceMin, priceMax, stock, active, supplierId);
    }

    public String search() {
        return search;
    }

    /** The unit of the stock shown and filtered; every unit's, summed, when absent. */
    public ProductSuggest withUnitId(Long unitId) {
        return new ProductSuggest(search, unitId, categoryId, tags, priceMin, priceMax, stock, active, supplierId);
    }

    public Long unitId() {
        return unitId;
    }

    /** Only the category's and its descendants'. */
    public ProductSuggest withCategoryId(Long categoryId) {
        return new ProductSuggest(search, unitId, categoryId, tags, priceMin, priceMax, stock, active, supplierId);
    }

    public Long categoryId() {
        return categoryId;
    }

    /** Only the products with every tag. */
    public ProductSuggest withTags(List<String> tags) {
        return new ProductSuggest(search, unitId, categoryId, tags, priceMin, priceMax, stock, active, supplierId);
    }

    public List<String> tags() {
        return tags;
    }

    /** Only from this price, in cents. */
    public ProductSuggest withPriceMin(Integer priceMin) {
        return new ProductSuggest(search, unitId, categoryId, tags, priceMin, priceMax, stock, active, supplierId);
    }

    public Integer priceMin() {
        return priceMin;
    }

    /** Only up to this price, in cents. */
    public ProductSuggest withPriceMax(Integer priceMax) {
        return new ProductSuggest(search, unitId, categoryId, tags, priceMin, priceMax, stock, active, supplierId);
    }

    public Integer priceMax() {
        return priceMax;
    }

    /** Only those of this stock (ALERT: low or out of stock). */
    public ProductSuggest withStock(StockFilter stock) {
        return new ProductSuggest(search, unitId, categoryId, tags, priceMin, priceMax, stock, active, supplierId);
    }

    public StockFilter stock() {
        return stock;
    }

    /** Only the active (true) or the inactive (false); all when absent. */
    public ProductSuggest withActive(Boolean active) {
        return new ProductSuggest(search, unitId, categoryId, tags, priceMin, priceMax, stock, active, supplierId);
    }

    public Boolean active() {
        return active;
    }

    /** Only the supplier's products. */
    public ProductSuggest withSupplierId(Long supplierId) {
        return new ProductSuggest(search, unitId, categoryId, tags, priceMin, priceMax, stock, active, supplierId);
    }

    public Long supplierId() {
        return supplierId;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /** What a suggestion matched. */
    @Schema(description = "What a suggestion matched")
    public enum SuggestionKind {

        /** The product's name. */
        NAME,

        /** Its SKU. */
        SKU;

        public static final JsonCodec<SuggestionKind> CODEC = Codecs.enumOf(SuggestionKind::valueOf);

        public static final ParamType<SuggestionKind> PARAM = ParamType.enumOf(values(), SuggestionKind::valueOf);
    }

    /**
     * What it answers.
     *
     * @param suggestions the suggestions
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(List<Suggestion> suggestions, ApiTiming timing) {
    }

    /**
     * What the search box suggests: a product's name or a SKU
     *
     * @param kind what it matched
     * @param value the name, in the request's language, or the SKU
     * @param count the products that hold it, under the filters
     */
    @Schema(description = "What the search box suggests: a product's name or a SKU")
    public record Suggestion(
            @Schema(description = "What it matched") SuggestionKind kind,
            @Schema(description = "The name, in the request's language, or the SKU") String value,
            @Schema(description = "The products that hold it, under the filters") Integer count) {

        public static final JsonCodec<Suggestion> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, Suggestion value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("kind");
                SuggestionKind.CODEC.write(out, value.kind);
                out.name("value");
                Codecs.STRING.write(out, value.value);
                out.name("count");
                Codecs.INT.write(out, value.count);
                out.endObject();
            }

            @Override
            public Suggestion read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                SuggestionKind kind = null;
                String value = null;
                Integer count = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "kind" -> kind = SuggestionKind.CODEC.read(in);
                    case "value" -> value = Codecs.STRING.read(in);
                    case "count" -> count = Codecs.INT.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new Suggestion(kind, value, count);
            }
        };
    }

    /** {@code GET /products/suggest}. */
    public static final class Contract extends ActionContract<ProductSuggest, List<Suggestion>, Outcome> {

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

        private Contract() {
            super(HttpMethod.GET, "/products/suggest", "catalog",
                    "The suggestions of the product search box",
                    ActionAnswer.listOf(Suggestion.CODEC, Suggestion.class),
                    CatalogStructs.Error.PRICE_RANGE);
        }

        @Override
        protected void write(ActionRequest request, ProductSuggest action) {
            request.set(this.search, action.search());
            request.set(this.unitId, action.unitId());
            request.set(this.categoryId, action.categoryId());
            request.set(this.tags, action.tags());
            request.set(this.priceMin, action.priceMin());
            request.set(this.priceMax, action.priceMax());
            request.set(this.stock, action.stock());
            request.set(this.active, action.active());
            request.set(this.supplierId, action.supplierId());
        }

        @Override
        protected ProductSuggest read(ActionRequest request) {
            return new ProductSuggest()
                    .withSearch(request.get(this.search))
                    .withUnitId(request.get(this.unitId))
                    .withCategoryId(request.get(this.categoryId))
                    .withTags(request.get(this.tags))
                    .withPriceMin(request.get(this.priceMin))
                    .withPriceMax(request.get(this.priceMax))
                    .withStock(request.get(this.stock))
                    .withActive(request.get(this.active))
                    .withSupplierId(request.get(this.supplierId));
        }

        @Override
        protected Outcome outcome(ApiReply<List<Suggestion>> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
