package br.com.wdc.petshop.api.catalog;

import java.util.List;

import br.com.wdc.framework.api.ApiError;
import br.com.wdc.framework.api.Codecs;
import br.com.wdc.framework.api.JsonCodec;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectInput;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectOutput;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * What more than one action of the subject {@code catalog} uses: its errors, a category's row and a product's detail.
 */
public final class CatalogStructs {


    private CatalogStructs() {
    }

    /** The failures of the subject {@code catalog}. */
    public enum Error implements ApiError {

        /** No such product. */
        PRODUCT_NOT_FOUND(404, "No such product.");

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
     * A category of products, with its products and its descendants'
     *
     * @param id the category's key
     * @param parentId its parent; null for a root
     * @param name its name, in the request's language
     * @param attributes the attributes its products have
     * @param relations its relations, in their order
     * @param productCount its products and its descendants'
     */
    @Schema(description = "A category of products, with its products and its descendants'")
    public record CategoryRow(
            @Schema(description = "The category's key") Long id,
            @Schema(description = "Its parent; null for a root") Long parentId,
            @Schema(description = "Its name, in the request's language") String name,
            @Schema(description = "The attributes its products have") List<String> attributes,
            @Schema(description = "Its relations, in their order") List<Relation> relations,
            @Schema(description = "Its products and its descendants'") Integer productCount) {

        public static final JsonCodec<CategoryRow> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, CategoryRow value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("id");
                Codecs.LONG.write(out, value.id);
                out.name("parentId");
                Codecs.LONG.write(out, value.parentId);
                out.name("name");
                Codecs.STRING.write(out, value.name);
                out.name("attributes");
                Codecs.listOf(Codecs.STRING).write(out, value.attributes);
                out.name("relations");
                Codecs.listOf(Relation.CODEC).write(out, value.relations);
                out.name("productCount");
                Codecs.INT.write(out, value.productCount);
                out.endObject();
            }

            @Override
            public CategoryRow read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                Long id = null;
                Long parentId = null;
                String name = null;
                List<String> attributes = List.of();
                List<Relation> relations = List.of();
                Integer productCount = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "id" -> id = Codecs.LONG.read(in);
                    case "parentId" -> parentId = Codecs.LONG.read(in);
                    case "name" -> name = Codecs.STRING.read(in);
                    case "attributes" -> attributes = Codecs.listOf(Codecs.STRING).read(in);
                    case "relations" -> relations = Codecs.listOf(Relation.CODEC).read(in);
                    case "productCount" -> productCount = Codecs.INT.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new CategoryRow(id, parentId, name, attributes, relations, productCount);
            }
        };
    }

    /**
     * A relation of a category to another
     *
     * @param kind IS_A or COMPATIBLE_WITH
     * @param targetId the other category
     */
    @Schema(description = "A relation of a category to another")
    public record Relation(
            @Schema(description = "IS_A or COMPATIBLE_WITH") String kind,
            @Schema(description = "The other category") Long targetId) {

        public static final JsonCodec<Relation> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, Relation value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("kind");
                Codecs.STRING.write(out, value.kind);
                out.name("targetId");
                Codecs.LONG.write(out, value.targetId);
                out.endObject();
            }

            @Override
            public Relation read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                String kind = null;
                Long targetId = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "kind" -> kind = Codecs.STRING.read(in);
                    case "targetId" -> targetId = Codecs.LONG.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new Relation(kind, targetId);
            }
        };
    }

    /**
     * A product, with its category, supplier and stock at each unit
     *
     * @param id the product's key
     * @param sku its SKU
     * @param ean its barcode (EAN-13); empty for none
     * @param name its name, in the request's language
     * @param line its kind and brand, the short name; empty for none
     * @param categoryId its category
     * @param categoryName its category's name, in the request's language
     * @param categoryPath the names from the root to its category
     * @param tags its tags
     * @param price its price, in cents
     * @param cost its cost, in cents
     * @param supplierId its supplier
     * @param supplierName its supplier's name
     * @param active whether it is sold
     * @param stock its stock at every unit
     * @param minimum its minimum at every unit
     * @param stockStatus OK, LOW or OUT_OF_STOCK, at every unit
     * @param levels its stock at each unit, by the unit's name
     */
    @Schema(description = "A product, with its category, supplier and stock at each unit")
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
            @Schema(description = "OK, LOW or OUT_OF_STOCK, at every unit") String stockStatus,
            @Schema(description = "Its stock at each unit, by the unit's name") List<ProductLevel> levels) {

        public static final JsonCodec<ProductDetail> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, ProductDetail value) {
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
                out.name("line");
                Codecs.STRING.write(out, value.line);
                out.name("categoryId");
                Codecs.LONG.write(out, value.categoryId);
                out.name("categoryName");
                Codecs.STRING.write(out, value.categoryName);
                out.name("categoryPath");
                Codecs.listOf(Codecs.STRING).write(out, value.categoryPath);
                out.name("tags");
                Codecs.listOf(Codecs.STRING).write(out, value.tags);
                out.name("price");
                Codecs.INT.write(out, value.price);
                out.name("cost");
                Codecs.INT.write(out, value.cost);
                out.name("supplierId");
                Codecs.LONG.write(out, value.supplierId);
                out.name("supplierName");
                Codecs.STRING.write(out, value.supplierName);
                out.name("active");
                Codecs.BOOLEAN.write(out, value.active);
                out.name("stock");
                Codecs.INT.write(out, value.stock);
                out.name("minimum");
                Codecs.INT.write(out, value.minimum);
                out.name("stockStatus");
                Codecs.STRING.write(out, value.stockStatus);
                out.name("levels");
                Codecs.listOf(ProductLevel.CODEC).write(out, value.levels);
                out.endObject();
            }

            @Override
            public ProductDetail read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                Long id = null;
                String sku = null;
                String ean = null;
                String name = null;
                String line = null;
                Long categoryId = null;
                String categoryName = null;
                List<String> categoryPath = List.of();
                List<String> tags = List.of();
                Integer price = null;
                Integer cost = null;
                Long supplierId = null;
                String supplierName = null;
                Boolean active = null;
                Integer stock = null;
                Integer minimum = null;
                String stockStatus = null;
                List<ProductLevel> levels = List.of();
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "id" -> id = Codecs.LONG.read(in);
                    case "sku" -> sku = Codecs.STRING.read(in);
                    case "ean" -> ean = Codecs.STRING.read(in);
                    case "name" -> name = Codecs.STRING.read(in);
                    case "line" -> line = Codecs.STRING.read(in);
                    case "categoryId" -> categoryId = Codecs.LONG.read(in);
                    case "categoryName" -> categoryName = Codecs.STRING.read(in);
                    case "categoryPath" -> categoryPath = Codecs.listOf(Codecs.STRING).read(in);
                    case "tags" -> tags = Codecs.listOf(Codecs.STRING).read(in);
                    case "price" -> price = Codecs.INT.read(in);
                    case "cost" -> cost = Codecs.INT.read(in);
                    case "supplierId" -> supplierId = Codecs.LONG.read(in);
                    case "supplierName" -> supplierName = Codecs.STRING.read(in);
                    case "active" -> active = Codecs.BOOLEAN.read(in);
                    case "stock" -> stock = Codecs.INT.read(in);
                    case "minimum" -> minimum = Codecs.INT.read(in);
                    case "stockStatus" -> stockStatus = Codecs.STRING.read(in);
                    case "levels" -> levels = Codecs.listOf(ProductLevel.CODEC).read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new ProductDetail(id, sku, ean, name, line, categoryId, categoryName, categoryPath, tags,
                        price, cost, supplierId, supplierName, active, stock, minimum, stockStatus, levels);
            }
        };
    }

    /**
     * A product's stock at a unit, with the unit's name
     *
     * @param unitId the unit
     * @param unitName its name
     * @param quantity how many there are
     * @param minimum its minimum
     * @param batch its batch; empty for none
     * @param expires when it expires, YYYY-MM-DD; null for never
     * @param status OK, LOW or OUT_OF_STOCK
     */
    @Schema(description = "A product's stock at a unit, with the unit's name")
    public record ProductLevel(
            @Schema(description = "The unit") Long unitId,
            @Schema(description = "Its name") String unitName,
            @Schema(description = "How many there are") Integer quantity,
            @Schema(description = "Its minimum") Integer minimum,
            @Schema(description = "Its batch; empty for none") String batch,
            @Schema(description = "When it expires, YYYY-MM-DD; null for never") String expires,
            @Schema(description = "OK, LOW or OUT_OF_STOCK") String status) {

        public static final JsonCodec<ProductLevel> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, ProductLevel value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("unitId");
                Codecs.LONG.write(out, value.unitId);
                out.name("unitName");
                Codecs.STRING.write(out, value.unitName);
                out.name("quantity");
                Codecs.INT.write(out, value.quantity);
                out.name("minimum");
                Codecs.INT.write(out, value.minimum);
                out.name("batch");
                Codecs.STRING.write(out, value.batch);
                out.name("expires");
                Codecs.STRING.write(out, value.expires);
                out.name("status");
                Codecs.STRING.write(out, value.status);
                out.endObject();
            }

            @Override
            public ProductLevel read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                Long unitId = null;
                String unitName = null;
                Integer quantity = null;
                Integer minimum = null;
                String batch = null;
                String expires = null;
                String status = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "unitId" -> unitId = Codecs.LONG.read(in);
                    case "unitName" -> unitName = Codecs.STRING.read(in);
                    case "quantity" -> quantity = Codecs.INT.read(in);
                    case "minimum" -> minimum = Codecs.INT.read(in);
                    case "batch" -> batch = Codecs.STRING.read(in);
                    case "expires" -> expires = Codecs.STRING.read(in);
                    case "status" -> status = Codecs.STRING.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new ProductLevel(unitId, unitName, quantity, minimum, batch, expires, status);
            }
        };
    }
}
