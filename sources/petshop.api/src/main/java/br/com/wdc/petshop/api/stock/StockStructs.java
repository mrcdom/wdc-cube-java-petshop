package br.com.wdc.petshop.api.stock;

import java.util.Set;

import br.com.wdc.framework.api.ApiError;
import br.com.wdc.framework.api.Codecs;
import br.com.wdc.framework.api.JsonCodec;
import br.com.wdc.framework.api.ParamType;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectInput;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectOutput;
import br.com.wdc.petshop.api.catalog.CatalogStructs.StockStatus;
import br.com.wdc.petshop.api.user.UserStructs.Profile;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * What more than one action of the subject {@code stock} uses: who moves and counts the stock, its errors,
         a level's and a
 * movement's rows.
 */
public final class StockStructs {

    /** Who moves the stock in, out or adjusts it. */
    public static final Set<Profile> MOVERS = Set.of(Profile.MANAGER, Profile.RECEPTIONIST, Profile.CASHIER);

    /** Who counts the stock and changes its levels. */
    public static final Set<Profile> MANAGERS = Set.of(Profile.MANAGER);

    private StockStructs() {
    }

    /** How a stock movement changes the stock. */
    @Schema(description = "How a stock movement changes the stock")
    public enum StockMovementKind {

        /** Goods in. */
        IN,

        /** Goods out. */
        OUT,

        /** The count set. */
        ADJUSTMENT;

        public static final JsonCodec<StockMovementKind> CODEC = Codecs.enumOf(StockMovementKind::valueOf);

        public static final ParamType<StockMovementKind> PARAM = ParamType.enumOf(values(), StockMovementKind::valueOf);
    }

    /** The failures of the subject {@code stock}. */
    public enum Error implements ApiError {

        /** No stock of the product at the unit. */
        LEVEL_NOT_FOUND(404, "The product has no stock at the unit."),

        /** A unit not among the user's. */
        UNIT_NOT_YOURS(403, "The unit is not one of the user's."),

        /** No such product. */
        PRODUCT_NOT_FOUND(404, "No such product."),

        /** An outflow that would leave the stock below zero (its param {@code quantity}). */
        SHORT(409, "Not enough stock."),

        /** A movement of no quantity. */
        QUANTITY_ZERO(400, "A movement moves something."),

        /** A quantity out of range. */
        INVALID_QUANTITY(400, "A quantity out of range."),

        /** A count of a product with no stock at the unit (its param {@code id}). */
        NO_STOCK(400, "A product counted has no stock at the unit."),

        /** A level's field out of range. */
        INVALID_LEVEL(400, "A minimum is not negative, a batch has up to 20 letters, an expiry is a day.");

        private final int status;

        private final String message;

        Error(int status, String message) {
            this.status = status;
            this.message = message;
        }

        @Override
        public String subject() {
            return "stock";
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
     * A product's stock at a unit, with the product's data
     *
     * @param productId the product
     * @param unitId the unit
     * @param quantity how many there are
     * @param minimum its minimum
     * @param batch its batch; empty for none
     * @param expires when it expires, YYYY-MM-DD; null for never
     * @param sku the product's SKU
     * @param productName its name, in the request's language
     * @param categoryId its category
     * @param categoryName its category's name, in the request's language
     * @param supplierId its supplier
     * @param supplierName its supplier's name
     * @param cost its cost, in cents
     * @param price its price, in cents
     * @param value the value tied up: quantity times cost, in cents
     * @param status how it stands
     */
    @Schema(description = "A product's stock at a unit, with the product's data")
    public record StockRow(
            @Schema(description = "The product") Long productId,
            @Schema(description = "The unit") Long unitId,
            @Schema(description = "How many there are") Integer quantity,
            @Schema(description = "Its minimum") Integer minimum,
            @Schema(description = "Its batch; empty for none") String batch,
            @Schema(description = "When it expires, YYYY-MM-DD; null for never") String expires,
            @Schema(description = "The product's SKU") String sku,
            @Schema(description = "Its name, in the request's language") String productName,
            @Schema(description = "Its category") Long categoryId,
            @Schema(description = "Its category's name, in the request's language") String categoryName,
            @Schema(description = "Its supplier") Long supplierId,
            @Schema(description = "Its supplier's name") String supplierName,
            @Schema(description = "Its cost, in cents") Integer cost,
            @Schema(description = "Its price, in cents") Integer price,
            @Schema(description = "The value tied up: quantity times cost, in cents") Integer value,
            @Schema(description = "How it stands") StockStatus status) {

        public static final JsonCodec<StockRow> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, StockRow value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("productId");
                Codecs.LONG.write(out, value.productId);
                out.name("unitId");
                Codecs.LONG.write(out, value.unitId);
                out.name("quantity");
                Codecs.INT.write(out, value.quantity);
                out.name("minimum");
                Codecs.INT.write(out, value.minimum);
                out.name("batch");
                Codecs.STRING.write(out, value.batch);
                out.name("expires");
                Codecs.STRING.write(out, value.expires);
                out.name("sku");
                Codecs.STRING.write(out, value.sku);
                out.name("productName");
                Codecs.STRING.write(out, value.productName);
                out.name("categoryId");
                Codecs.LONG.write(out, value.categoryId);
                out.name("categoryName");
                Codecs.STRING.write(out, value.categoryName);
                out.name("supplierId");
                Codecs.LONG.write(out, value.supplierId);
                out.name("supplierName");
                Codecs.STRING.write(out, value.supplierName);
                out.name("cost");
                Codecs.INT.write(out, value.cost);
                out.name("price");
                Codecs.INT.write(out, value.price);
                out.name("value");
                Codecs.INT.write(out, value.value);
                out.name("status");
                StockStatus.CODEC.write(out, value.status);
                out.endObject();
            }

            @Override
            public StockRow read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                Long productId = null;
                Long unitId = null;
                Integer quantity = null;
                Integer minimum = null;
                String batch = null;
                String expires = null;
                String sku = null;
                String productName = null;
                Long categoryId = null;
                String categoryName = null;
                Long supplierId = null;
                String supplierName = null;
                Integer cost = null;
                Integer price = null;
                Integer value = null;
                StockStatus status = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "productId" -> productId = Codecs.LONG.read(in);
                    case "unitId" -> unitId = Codecs.LONG.read(in);
                    case "quantity" -> quantity = Codecs.INT.read(in);
                    case "minimum" -> minimum = Codecs.INT.read(in);
                    case "batch" -> batch = Codecs.STRING.read(in);
                    case "expires" -> expires = Codecs.STRING.read(in);
                    case "sku" -> sku = Codecs.STRING.read(in);
                    case "productName" -> productName = Codecs.STRING.read(in);
                    case "categoryId" -> categoryId = Codecs.LONG.read(in);
                    case "categoryName" -> categoryName = Codecs.STRING.read(in);
                    case "supplierId" -> supplierId = Codecs.LONG.read(in);
                    case "supplierName" -> supplierName = Codecs.STRING.read(in);
                    case "cost" -> cost = Codecs.INT.read(in);
                    case "price" -> price = Codecs.INT.read(in);
                    case "value" -> value = Codecs.INT.read(in);
                    case "status" -> status = StockStatus.CODEC.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new StockRow(productId, unitId, quantity, minimum, batch, expires, sku, productName,
                        categoryId, categoryName, supplierId, supplierName, cost, price, value, status);
            }
        };
    }

    /**
     * A product's stock at a unit
     *
     * @param productId the product
     * @param unitId the unit
     * @param quantity how many there are
     * @param minimum its minimum, under which it is low
     * @param batch its batch; empty for none
     * @param expires when it expires, YYYY-MM-DD; null for never
     */
    @Schema(description = "A product's stock at a unit")
    public record LevelRow(
            @Schema(description = "The product") Long productId,
            @Schema(description = "The unit") Long unitId,
            @Schema(description = "How many there are") Integer quantity,
            @Schema(description = "Its minimum, under which it is low") Integer minimum,
            @Schema(description = "Its batch; empty for none") String batch,
            @Schema(description = "When it expires, YYYY-MM-DD; null for never") String expires) {

        public static final JsonCodec<LevelRow> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, LevelRow value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("productId");
                Codecs.LONG.write(out, value.productId);
                out.name("unitId");
                Codecs.LONG.write(out, value.unitId);
                out.name("quantity");
                Codecs.INT.write(out, value.quantity);
                out.name("minimum");
                Codecs.INT.write(out, value.minimum);
                out.name("batch");
                Codecs.STRING.write(out, value.batch);
                out.name("expires");
                Codecs.STRING.write(out, value.expires);
                out.endObject();
            }

            @Override
            public LevelRow read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                Long productId = null;
                Long unitId = null;
                Integer quantity = null;
                Integer minimum = null;
                String batch = null;
                String expires = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "productId" -> productId = Codecs.LONG.read(in);
                    case "unitId" -> unitId = Codecs.LONG.read(in);
                    case "quantity" -> quantity = Codecs.INT.read(in);
                    case "minimum" -> minimum = Codecs.INT.read(in);
                    case "batch" -> batch = Codecs.STRING.read(in);
                    case "expires" -> expires = Codecs.STRING.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new LevelRow(productId, unitId, quantity, minimum, batch, expires);
            }
        };
    }

    /**
     * A movement of a product's stock at a unit
     *
     * @param id the movement's key
     * @param productId the product
     * @param unitId the unit
     * @param kind how it changed the stock
     * @param quantity how many: negative leaves the stock
     * @param at when, YYYY-MM-DDTHH:MM
     * @param userId who moved it
     */
    @Schema(description = "A movement of a product's stock at a unit")
    public record MovementRow(
            @Schema(description = "The movement's key") Long id,
            @Schema(description = "The product") Long productId,
            @Schema(description = "The unit") Long unitId,
            @Schema(description = "How it changed the stock") StockMovementKind kind,
            @Schema(description = "How many: negative leaves the stock") Integer quantity,
            @Schema(description = "When, YYYY-MM-DDTHH:MM") String at,
            @Schema(description = "Who moved it") Long userId) {

        public static final JsonCodec<MovementRow> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, MovementRow value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("id");
                Codecs.LONG.write(out, value.id);
                out.name("productId");
                Codecs.LONG.write(out, value.productId);
                out.name("unitId");
                Codecs.LONG.write(out, value.unitId);
                out.name("kind");
                StockMovementKind.CODEC.write(out, value.kind);
                out.name("quantity");
                Codecs.INT.write(out, value.quantity);
                out.name("at");
                Codecs.STRING.write(out, value.at);
                out.name("userId");
                Codecs.LONG.write(out, value.userId);
                out.endObject();
            }

            @Override
            public MovementRow read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                Long id = null;
                Long productId = null;
                Long unitId = null;
                StockMovementKind kind = null;
                Integer quantity = null;
                String at = null;
                Long userId = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "id" -> id = Codecs.LONG.read(in);
                    case "productId" -> productId = Codecs.LONG.read(in);
                    case "unitId" -> unitId = Codecs.LONG.read(in);
                    case "kind" -> kind = StockMovementKind.CODEC.read(in);
                    case "quantity" -> quantity = Codecs.INT.read(in);
                    case "at" -> at = Codecs.STRING.read(in);
                    case "userId" -> userId = Codecs.LONG.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new MovementRow(id, productId, unitId, kind, quantity, at, userId);
            }
        };
    }
}
