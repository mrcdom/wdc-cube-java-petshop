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
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * A page of products, by name in the request's language: those every word of the search finds in their name, SKU,
 * EAN or category, of a supplier or of every one, active or not, with the stock of a unit or of every one. The list's
 * other filters and orders come with the products' screen (pet shop D30).
 */
public final class ProductQuery implements ApiAction<ProductQuery.Outcome> {

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    /** How many products a page has when the request does not say. */
    public static final int DEFAULT_SIZE = 25;

    /** The most products a page has. */
    public static final int MAX_SIZE = 100;

    /**
     * What it answers.
     *
     * @param page   the page of products
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(ProductPage page, ApiTiming timing) {
    }

    private final String search;

    private final Long unitId;

    private final Long supplierId;

    private final Boolean active;

    private final Integer page;

    private final Integer size;

    public ProductQuery() {
        this(null, null, null, null, null, null);
    }

    private ProductQuery(String search, Long unitId, Long supplierId, Boolean active, Integer page, Integer size) {
        this.search = search;
        this.unitId = unitId;
        this.supplierId = supplierId;
        this.active = active;
        this.page = page;
        this.size = size;
    }

    /** The words to find, each in the name, the SKU, the EAN or the category, accents and case aside. */
    public ProductQuery withSearch(String search) {
        return new ProductQuery(search, unitId, supplierId, active, page, size);
    }

    /** The unit whose stock the rows show; none: every unit's, summed. */
    public ProductQuery withUnitId(Long unitId) {
        return new ProductQuery(search, unitId, supplierId, active, page, size);
    }

    /** Only the supplier's products. */
    public ProductQuery withSupplierId(Long supplierId) {
        return new ProductQuery(search, unitId, supplierId, active, page, size);
    }

    /** Only the active ({@code true}) or the inactive ({@code false}); none: all. */
    public ProductQuery withActive(Boolean active) {
        return new ProductQuery(search, unitId, supplierId, active, page, size);
    }

    /** The page, from 0; past the last, the last. */
    public ProductQuery withPage(Integer page) {
        return new ProductQuery(search, unitId, supplierId, active, page, size);
    }

    /** How many products a page has. */
    public ProductQuery withSize(Integer size) {
        return new ProductQuery(search, unitId, supplierId, active, page, size);
    }

    public String search() {
        return search;
    }

    public Long unitId() {
        return unitId;
    }

    public Long supplierId() {
        return supplierId;
    }

    public Boolean active() {
        return active;
    }

    public Integer page() {
        return page;
    }

    public Integer size() {
        return size;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /** {@code GET /products?q=&unit=&supplier=&active=&page=&size=}. */
    public static final class Contract extends ActionContract<ProductQuery, ProductPage, Outcome> {

        private final ActionParam<String> search = query("q", ParamType.STRING,
                "The words to find, each in the name, the SKU, the EAN or the category, accents and case aside");
        private final ActionParam<Long> unitId = query("unit", ParamType.LONG,
                "The unit whose stock the rows show; every unit's, summed, when absent").atLeast(1);
        private final ActionParam<Long> supplierId = query("supplier", ParamType.LONG, "Only the supplier's products")
                .atLeast(1);
        private final ActionParam<Boolean> active = query("active", ParamType.BOOLEAN,
                "Only the active (true) or the inactive (false); all when absent");
        private final ActionParam<Integer> page = query("page", ParamType.INT,
                "The page, from 0; past the last, the last; 0 when absent").atLeast(0);
        private final ActionParam<Integer> size = query("size", ParamType.INT,
                "How many products a page has, 1 to " + MAX_SIZE + "; " + DEFAULT_SIZE + " when absent")
                .atLeast(1)
                .atMost(MAX_SIZE);

        private Contract() {
            super(HttpMethod.GET, "/products", "catalog", "A page of products, by name",
                    ActionAnswer.of(ProductPage.CODEC, ProductPage.class));
        }

        @Override
        protected void write(ActionRequest request, ProductQuery action) {
            request.set(search, action.search());
            request.set(unitId, action.unitId());
            request.set(supplierId, action.supplierId());
            request.set(active, action.active());
            request.set(page, action.page());
            request.set(size, action.size());
        }

        @Override
        protected ProductQuery read(ActionRequest request) {
            return new ProductQuery().withSearch(request.get(search))
                    .withUnitId(request.get(unitId))
                    .withSupplierId(request.get(supplierId))
                    .withActive(request.get(active))
                    .withPage(request.get(page))
                    .withSize(request.get(size));
        }

        @Override
        protected Outcome outcome(ApiReply<ProductPage> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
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

    /**
     * A product as a list shows it
     *
     * @param id the product's key
     * @param sku the SKU
     * @param ean the barcode (EAN-13); empty for none
     * @param name the name, in the request's language
     * @param price the price, in cents
     * @param cost the cost, in cents
     * @param stock the stock: of the unit asked, or of every unit
     * @param active whether it is sold
     * @param supplierId its supplier
     * @param categoryName its category's name, in the request's language
     */
    @Schema(description = "A product as a list shows it")
    public record ProductRow(
            @Schema(description = "The product's key") Long id,
            @Schema(description = "The SKU") String sku,
            @Schema(description = "The barcode (EAN-13); empty for none") String ean,
            @Schema(description = "The name, in the request's language") String name,
            @Schema(description = "The price, in cents") Integer price,
            @Schema(description = "The cost, in cents") Integer cost,
            @Schema(description = "The stock: of the unit asked, or of every unit") Integer stock,
            @Schema(description = "Whether it is sold") Boolean active,
            @Schema(description = "Its supplier") Long supplierId,
            @Schema(description = "Its category's name, in the request's language") String categoryName) {

        public static final JsonCodec<ProductRow> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, ProductRow value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("id");
                Codecs.LONG.write(out, value.id);
                out.name("sku");
                Codecs.STRING.write(out, value.sku);
                out.name("ean");
                Codecs.STRING.write(out, value.ean);
                out.name("name");
                Codecs.STRING.write(out, value.name);
                out.name("price");
                Codecs.INT.write(out, value.price);
                out.name("cost");
                Codecs.INT.write(out, value.cost);
                out.name("stock");
                Codecs.INT.write(out, value.stock);
                out.name("active");
                Codecs.BOOLEAN.write(out, value.active);
                out.name("supplierId");
                Codecs.LONG.write(out, value.supplierId);
                out.name("categoryName");
                Codecs.STRING.write(out, value.categoryName);
                out.endObject();
            }

            @Override
            public ProductRow read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                Long id = null;
                String sku = null;
                String ean = null;
                String name = null;
                Integer price = null;
                Integer cost = null;
                Integer stock = null;
                Boolean active = null;
                Long supplierId = null;
                String categoryName = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "id" -> id = Codecs.LONG.read(in);
                    case "sku" -> sku = Codecs.STRING.read(in);
                    case "ean" -> ean = Codecs.STRING.read(in);
                    case "name" -> name = Codecs.STRING.read(in);
                    case "price" -> price = Codecs.INT.read(in);
                    case "cost" -> cost = Codecs.INT.read(in);
                    case "stock" -> stock = Codecs.INT.read(in);
                    case "active" -> active = Codecs.BOOLEAN.read(in);
                    case "supplierId" -> supplierId = Codecs.LONG.read(in);
                    case "categoryName" -> categoryName = Codecs.STRING.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new ProductRow(id, sku, ean, name, price, cost, stock, active, supplierId, categoryName);
            }
        };
    }
}
