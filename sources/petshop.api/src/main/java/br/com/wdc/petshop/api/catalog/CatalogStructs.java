package br.com.wdc.petshop.api.catalog;

import java.util.List;
import java.util.Set;

import br.com.wdc.framework.api.ApiError;
import br.com.wdc.framework.api.Codecs;
import br.com.wdc.framework.api.JsonCodec;
import br.com.wdc.framework.api.JsonRecord;
import br.com.wdc.framework.api.ParamType;
import br.com.wdc.petshop.api.user.UserStructs.Profile;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * What more than one action of the subject {@code catalog} uses: who changes the catalog, the list's filters, its
 * errors, a product's rows and registration, and the categories.
 */
public final class CatalogStructs {

    /** Who registers products, imports them and changes the categories. */
    public static final Set<Profile> WRITERS = Set.of(Profile.MANAGER);

    /** How many suggestions the search box gets at most. */
    public static final int SUGGESTIONS_MAX = 8;

    /** The largest price or cost, in cents. */
    public static final int MAX_PRICE = 10_000_000;

    /** The fields a list of products orders by: the criteria's fields of the same names. */
    public enum ProductSort {

        /** Its id. */
        ID,

        /** Its SKU. */
        SKU,

        /** Its name. */
        NAME,

        /** Its category's name. */
        CATEGORY_NAME,

        /** Its price. */
        PRICE,

        /** Its cost. */
        COST,

        /** Its stock. */
        STOCK,

        /** Its supplier's name. */
        SUPPLIER_NAME,

        /** Whether it is on sale. */
        ACTIVE;
    }

    /** The products a list keeps by their stock. */
    @Schema(description = "The products a list keeps by their stock")
    public enum StockFilter {

        /** Above their minimum. */
        OK,

        /** At their minimum or below, some left. */
        LOW,

        /** None left. */
        OUT_OF_STOCK,

        /** Low or out of stock. */
        ALERT;

        public static final JsonCodec<StockFilter> CODEC = Codecs.enumOf(StockFilter::valueOf);

        public static final ParamType<StockFilter> PARAM = ParamType.enumOf(values(), StockFilter::valueOf);
    }

    /** How a product's stock stands. */
    @Schema(description = "How a product's stock stands")
    public enum StockStatus {

        /** Above its minimum. */
        OK,

        /** At its minimum or below. */
        LOW,

        /** None left. */
        OUT_OF_STOCK;

        public static final JsonCodec<StockStatus> CODEC = Codecs.enumOf(StockStatus::valueOf);

        public static final ParamType<StockStatus> PARAM = ParamType.enumOf(values(), StockStatus::valueOf);
    }

    /** How two categories relate. */
    @Schema(description = "How two categories relate")
    public enum CategoryRelationKind {

        /** The child is a kind of the parent: the tree. */
        IS_A,

        /** They go together. */
        COMPATIBLE_WITH;

        public static final JsonCodec<CategoryRelationKind> CODEC = Codecs.enumOf(CategoryRelationKind::valueOf);

        public static final ParamType<CategoryRelationKind> PARAM = ParamType.enumOf(values(),
                CategoryRelationKind::valueOf);
    }

    /** A price range the list's panel counts, in cents, both ends included. */
    public record PriceBucket(int min, int max) {
    }

    /** The price ranges the panel counts and offers, in cents: disjoint, up to R$ 600. */
    public static final List<PriceBucket> PRICE_BUCKETS = List.of(new PriceBucket(0, 1999), new PriceBucket(2000, 4999),
            new PriceBucket(5000, 9999), new PriceBucket(10000, 19999), new PriceBucket(20000, 60000));

    private CatalogStructs() {
    }

    /** The failures of the subject {@code catalog}. */
    public enum Error implements ApiError {

        /** No such product. */
        PRODUCT_NOT_FOUND(404, "No such product."),

        /** A price range whose start is past its end. */
        PRICE_RANGE(400, "A price range's start is not past its end."),

        /** A product's category that does not exist. */
        CATEGORY_MISSING(400, "No such category."),

        /** A product's category with subcategories. */
        CATEGORY_NOT_LEAF(400, "A product's category has no subcategories."),

        /** A barcode that is no EAN-13. */
        EAN_INVALID(400, "An EAN-13 with a wrong check digit."),

        /** A barcode another product has. */
        EAN_TAKEN(409, "Another product has the EAN."),

        /** A product's supplier that does not exist. */
        SUPPLIER_MISSING(400, "No such supplier."),

        /** A tag out of its format (its param {@code tag}). */
        TAG_INVALID(400, "A tag has lowercase letters, digits, - and _."),

        /** A product's name missing or too long. */
        INVALID_NAME(400, "A name has 1 to 120 letters."),

        /** A price or a cost missing or out of range. */
        INVALID_PRICE(400, "A price or cost is 0 to R$ 100,000.00."),

        /** A spreadsheet with no lines. */
        FILE_EMPTY(400, "The spreadsheet is empty."),

        /** A required column missing from the header (its param {@code column}). */
        COLUMN_MISSING(400, "The spreadsheet lacks a column."),

        /** An import's line whose SKU no product has (its param {@code sku}). */
        SKU_MISSING(400, "No product has the SKU."),

        /** An import's new product with no name. */
        NAME_EMPTY(400, "The name is empty."),

        /** An import's new product with no price. */
        PRICE_EMPTY(400, "The price is empty."),

        /** An import's new product with no category. */
        CATEGORY_EMPTY(400, "The category is empty."),

        /** An import's price, cost, category or supplier that is no number. */
        PRICE_INVALID(400, "The price is no amount."),

        /** A category model with a key twice. */
        CATEGORY_IDS_REPEATED(400, "A category's key is repeated."),

        /** A parent not in the model (its param {@code id}). */
        PARENT_MISSING(400, "A parent is not in the model."),

        /** A relation's target not in the model (its param {@code id}). */
        RELATION_MISSING(400, "A relation's target is not in the model."),

        /** A category that is its own ancestor (its param {@code name}). */
        CYCLE(400, "The tree has a cycle."),

        /** A category with products the model leaves out (its param {@code id}). */
        CATEGORY_IN_USE(409, "A category with products stays."),

        /** A category's field out of range. */
        INVALID_CATEGORY(400, "A category's name has 1 to 60 letters, a relation is IS_A or COMPATIBLE_WITH.");

        private final int status;

        private final String message;

        Error(int status, String message) {
            this.status = status;
            this.message = message;
        }

        @Override
        public String subject() {
            return "catalog";
        }

        @Override
        public int status() {
            return this.status;
        }

        @Override
        public String message() {
            return this.message;
        }
    }

    /**
     * A product of the list, with its category, supplier and stock
     *
     * @param id           the product's key
     * @param sku          its SKU
     * @param ean          its barcode (EAN-13); empty for none
     * @param name         its name, in the request's language
     * @param line         its kind and brand, the short name; empty for none
     * @param categoryId   its category
     * @param categoryName its category's name, in the request's language
     * @param categoryPath the names from the root to its category
     * @param tags         its tags
     * @param price        its price, in cents
     * @param cost         its cost, in cents
     * @param supplierId   its supplier
     * @param supplierName its supplier's name
     * @param active       whether it is sold
     * @param stock        its stock at the unit asked for, or at every unit
     * @param minimum      its minimum, likewise
     * @param stockStatus  its stock's, likewise
     */
    @Schema(description = "A product of the list, with its category, supplier and stock")
    @JsonRecord
    public record ProductRow(
            @Schema(description = "The product's key") Long id,
            @Schema(description = "Its SKU") String sku,
            @Schema(description = "Its barcode (EAN-13); empty for none") String ean,
            @Schema(description = "Its name, in the request's language") String name,
            @Schema(description = "Its kind and brand, the short name; empty for none") String line,
            @Schema(description = "Its category") Long categoryId,
            @Schema(description = "Its category's name, in the request's language") String categoryName,
            @Schema(description = "The names from the root to its category") List<String> categoryPath,
            @Schema(description = "Its tags") List<String> tags,
            @Schema(description = "Its price, in cents") Integer price,
            @Schema(description = "Its cost, in cents") Integer cost,
            @Schema(description = "Its supplier") Long supplierId,
            @Schema(description = "Its supplier's name") String supplierName,
            @Schema(description = "Whether it is sold") Boolean active,
            @Schema(description = "Its stock at the unit asked for, or at every unit") Integer stock,
            @Schema(description = "Its minimum, likewise") Integer minimum,
            @Schema(description = "Its stock's, likewise") StockStatus stockStatus) {

        public static final JsonCodec<ProductRow> CODEC = CatalogStructsProductRowCodec.INSTANCE;
    }

    /**
     * What a product's registration writes: every field
     *
     * @param name       its name, 1 to 120 letters, in the request's language
     * @param ean        its barcode (EAN-13); empty for none
     * @param categoryId its category: one with no subcategories
     * @param supplierId its supplier
     * @param tags       its tags: lowercase letters, digits, - and _, up to 32
     * @param price      its price, in cents, 0 to R$ 100,000.00
     * @param cost       its cost, in cents, likewise
     * @param active     whether it is sold; true when absent
     */
    @Schema(description = "What a product's registration writes: every field")
    @JsonRecord
    public record ProductFields(
            @Schema(description = "Its name, 1 to 120 letters, in the request's language") String name,
            @Schema(description = "Its barcode (EAN-13); empty for none") String ean,
            @Schema(description = "Its category: one with no subcategories") Long categoryId,
            @Schema(description = "Its supplier") Long supplierId,
            @Schema(description = "Its tags: lowercase letters, digits, - and _, up to 32") List<String> tags,
            @Schema(description = "Its price, in cents, 0 to R$ 100,000.00") Integer price,
            @Schema(description = "Its cost, in cents, likewise") Integer cost,
            @Schema(description = "Whether it is sold; true when absent") Boolean active) {

        public static final JsonCodec<ProductFields> CODEC = CatalogStructsProductFieldsCodec.INSTANCE;
    }

    /**
     * A category of products, with its products and its descendants'
     *
     * @param id           the category's key
     * @param parentId     its parent; null for a root
     * @param name         its name, in the request's language
     * @param attributes   the attributes its products have
     * @param relations    its relations, in their order
     * @param productCount its products and its descendants'
     */
    @Schema(description = "A category of products, with its products and its descendants'")
    @JsonRecord
    public record CategoryRow(
            @Schema(description = "The category's key") Long id,
            @Schema(description = "Its parent; null for a root") Long parentId,
            @Schema(description = "Its name, in the request's language") String name,
            @Schema(description = "The attributes its products have") List<String> attributes,
            @Schema(description = "Its relations, in their order") List<Relation> relations,
            @Schema(description = "Its products and its descendants'") Integer productCount) {

        public static final JsonCodec<CategoryRow> CODEC = CatalogStructsCategoryRowCodec.INSTANCE;
    }

    /**
     * A category as the model saves it
     *
     * @param id         its key: a new one for a category the model adds
     * @param parentId   its parent; null for a root
     * @param name       its name, 1 to 60 letters, in the request's language
     * @param attributes the attributes its products have
     * @param relations  its relations, in their order
     */
    @Schema(description = "A category as the model saves it")
    @JsonRecord
    public record CategoryFields(
            @Schema(description = "Its key: a new one for a category the model adds") Long id,
            @Schema(description = "Its parent; null for a root") Long parentId,
            @Schema(description = "Its name, 1 to 60 letters, in the request's language") String name,
            @Schema(description = "The attributes its products have") List<String> attributes,
            @Schema(description = "Its relations, in their order") List<Relation> relations) {

        public static final JsonCodec<CategoryFields> CODEC = CatalogStructsCategoryFieldsCodec.INSTANCE;
    }

    /**
     * A relation of a category to another
     *
     * @param kind     how they relate
     * @param targetId the other category
     */
    @Schema(description = "A relation of a category to another")
    @JsonRecord
    public record Relation(
            @Schema(description = "How they relate") CategoryRelationKind kind,
            @Schema(description = "The other category") Long targetId) {

        public static final JsonCodec<Relation> CODEC = CatalogStructsRelationCodec.INSTANCE;
    }

    /**
     * A product, with its category, supplier and stock at each unit
     *
     * @param id           the product's key
     * @param sku          its SKU
     * @param ean          its barcode (EAN-13); empty for none
     * @param name         its name, in the request's language
     * @param line         its kind and brand, the short name; empty for none
     * @param categoryId   its category
     * @param categoryName its category's name, in the request's language
     * @param categoryPath the names from the root to its category
     * @param tags         its tags
     * @param price        its price, in cents
     * @param cost         its cost, in cents
     * @param supplierId   its supplier
     * @param supplierName its supplier's name
     * @param active       whether it is sold
     * @param stock        its stock at every unit
     * @param minimum      its minimum at every unit
     * @param stockStatus  its stock, at every unit
     * @param levels       its stock at each unit, by the unit's name
     */
    @Schema(description = "A product, with its category, supplier and stock at each unit")
    @JsonRecord
    public record ProductDetail(
            @Schema(description = "The product's key") Long id,
            @Schema(description = "Its SKU") String sku,
            @Schema(description = "Its barcode (EAN-13); empty for none") String ean,
            @Schema(description = "Its name, in the request's language") String name,
            @Schema(description = "Its kind and brand, the short name; empty for none") String line,
            @Schema(description = "Its category") Long categoryId,
            @Schema(description = "Its category's name, in the request's language") String categoryName,
            @Schema(description = "The names from the root to its category") List<String> categoryPath,
            @Schema(description = "Its tags") List<String> tags,
            @Schema(description = "Its price, in cents") Integer price,
            @Schema(description = "Its cost, in cents") Integer cost,
            @Schema(description = "Its supplier") Long supplierId,
            @Schema(description = "Its supplier's name") String supplierName,
            @Schema(description = "Whether it is sold") Boolean active,
            @Schema(description = "Its stock at every unit") Integer stock,
            @Schema(description = "Its minimum at every unit") Integer minimum,
            @Schema(description = "Its stock, at every unit") StockStatus stockStatus,
            @Schema(description = "Its stock at each unit, by the unit's name") List<ProductLevel> levels) {

        public static final JsonCodec<ProductDetail> CODEC = CatalogStructsProductDetailCodec.INSTANCE;
    }

    /**
     * A product's stock at a unit, with the unit's name
     *
     * @param unitId   the unit
     * @param unitName its name
     * @param quantity how many there are
     * @param minimum  its minimum
     * @param batch    its batch; empty for none
     * @param expires  when it expires, YYYY-MM-DD; null for never
     * @param status   its stock there
     */
    @Schema(description = "A product's stock at a unit, with the unit's name")
    @JsonRecord
    public record ProductLevel(
            @Schema(description = "The unit") Long unitId,
            @Schema(description = "Its name") String unitName,
            @Schema(description = "How many there are") Integer quantity,
            @Schema(description = "Its minimum") Integer minimum,
            @Schema(description = "Its batch; empty for none") String batch,
            @Schema(description = "When it expires, YYYY-MM-DD; null for never") String expires,
            @Schema(description = "Its stock there") StockStatus status) {

        public static final JsonCodec<ProductLevel> CODEC = CatalogStructsProductLevelCodec.INSTANCE;
    }
}
