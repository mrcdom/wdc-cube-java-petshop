package br.com.wdc.petshop.api.supplier;

import java.util.List;
import java.util.Set;

import br.com.wdc.framework.api.ApiError;
import br.com.wdc.framework.api.Codecs;
import br.com.wdc.framework.api.JsonCodec;
import br.com.wdc.framework.api.ParamType;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectInput;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectOutput;
import br.com.wdc.petshop.api.user.UserStructs.Profile;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * What more than one action of the subject {@code supplier} uses: who may change suppliers, its errors,
         the supplier's row, its
 * purchase orders' rows and what they write.
 */
public final class SupplierStructs {

    /** Who registers and changes suppliers and their purchase orders. */
    public static final Set<Profile> WRITERS = Set.of(Profile.MANAGER);

    private SupplierStructs() {
    }

    /** The fields a list of suppliers orders by: the criteria's fields of the same names. */
    public enum SupplierSort {

        /** Its id. */
        ID,

        /** Its name. */
        NAME,

        /** Its CNPJ. */
        CNPJ,

        /** The days it takes to deliver. */
        LEAD_DAYS,

        /** How many products it supplies. */
        PRODUCT_COUNT,

        /** How many of its orders are open. */
        OPEN_ORDERS;
    }

    /** Where an order to a supplier is. */
    @Schema(description = "Where an order to a supplier is")
    public enum PurchaseOrderStatus {

        /** Being written. */
        DRAFT,

        /** Sent to the supplier. */
        SENT,

        /** Its goods in the stock. */
        RECEIVED;

        public static final JsonCodec<PurchaseOrderStatus> CODEC = Codecs.enumOf(PurchaseOrderStatus::valueOf);

        public static final ParamType<PurchaseOrderStatus> PARAM = ParamType.enumOf(values(), PurchaseOrderStatus::valueOf);
    }

    /** The failures of the subject {@code supplier}. */
    public enum Error implements ApiError {

        /** No such supplier. */
        SUPPLIER_NOT_FOUND(404, "No such supplier."),

        /** A name missing or longer than 80. */
        INVALID_NAME(400, "The name has 1 to 80 letters."),

        /** A CNPJ whose check digits are wrong. */
        CNPJ_INVALID(400, "Invalid CNPJ."),

        /** Another supplier has the CNPJ. */
        CNPJ_TAKEN(409, "Another supplier has this CNPJ."),

        /** A contact without a name, or too long. */
        INVALID_CONTACT(400, "A contact has a name of 1 to 60 letters."),

        /** A lead time out of range. */
        INVALID_LEAD_DAYS(400, "The lead time is 0 to 120 days."),

        /** The supplier has products or purchase orders. */
        SUPPLIER_IN_USE(409, "The supplier has products or purchase orders."),

        /** No such purchase order of the supplier. */
        ORDER_NOT_FOUND(404, "No such purchase order."),

        /** A unit that does not exist, or is not the user's. */
        UNIT_MISSING(400, "The unit is not one of the user's."),

        /** A product that does not exist. */
        PRODUCT_MISSING(400, "The product does not exist."),

        /** A product of another supplier (its param {@code name}). */
        PRODUCT_NOT_OF_SUPPLIER(400, "The product is another supplier's."),

        /** An item's quantity or cost out of range. */
        INVALID_QUANTITY(400, "A quantity is 1 to 100,000 and a cost is not negative."),

        /** A status before the order's. */
        ORDER_BACK(409, "A purchase order's status only moves forward."),

        /** Items changed outside a draft. */
        ORDER_ITEMS(409, "Only a draft's items change.");

        private final int status;

        private final String message;

        Error(int status, String message) {
            this.status = status;
            this.message = message;
        }

        @Override
        public String subject() {
            return "supplier";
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
     * A supplier, with its product and open order counts
     *
     * @param id the supplier's key
     * @param name the name
     * @param cnpj the CNPJ, digits only
     * @param contacts its contacts, in their order
     * @param leadDays its lead time, in days
     * @param productCount how many products it supplies
     * @param openOrders how many of its purchase orders are not received
     */
    @Schema(description = "A supplier, with its product and open order counts")
    public record SupplierRow(
            @Schema(description = "The supplier's key") Long id,
            @Schema(description = "The name") String name,
            @Schema(description = "The CNPJ, digits only") String cnpj,
            @Schema(description = "Its contacts, in their order") List<Contact> contacts,
            @Schema(description = "Its lead time, in days") Integer leadDays,
            @Schema(description = "How many products it supplies") Integer productCount,
            @Schema(description = "How many of its purchase orders are not received") Integer openOrders) {

        public static final JsonCodec<SupplierRow> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, SupplierRow value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("id");
                Codecs.LONG.write(out, value.id);
                out.name("name");
                Codecs.STRING.write(out, value.name);
                out.name("cnpj");
                Codecs.STRING.write(out, value.cnpj);
                out.name("contacts");
                Codecs.listOf(Contact.CODEC).write(out, value.contacts);
                out.name("leadDays");
                Codecs.INT.write(out, value.leadDays);
                out.name("productCount");
                Codecs.INT.write(out, value.productCount);
                out.name("openOrders");
                Codecs.INT.write(out, value.openOrders);
                out.endObject();
            }

            @Override
            public SupplierRow read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                Long id = null;
                String name = null;
                String cnpj = null;
                List<Contact> contacts = List.of();
                Integer leadDays = null;
                Integer productCount = null;
                Integer openOrders = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "id" -> id = Codecs.LONG.read(in);
                    case "name" -> name = Codecs.STRING.read(in);
                    case "cnpj" -> cnpj = Codecs.STRING.read(in);
                    case "contacts" -> contacts = Codecs.listOf(Contact.CODEC).read(in);
                    case "leadDays" -> leadDays = Codecs.INT.read(in);
                    case "productCount" -> productCount = Codecs.INT.read(in);
                    case "openOrders" -> openOrders = Codecs.INT.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new SupplierRow(id, name, cnpj, contacts, leadDays, productCount, openOrders);
            }
        };
    }

    /**
     * A contact at a supplier
     *
     * @param name the name, 1 to 60 letters
     * @param phone the phone, digits only; empty when none
     * @param email the e-mail; empty when none
     */
    @Schema(description = "A contact at a supplier")
    public record Contact(
            @Schema(description = "The name, 1 to 60 letters") String name,
            @Schema(description = "The phone, digits only; empty when none") String phone,
            @Schema(description = "The e-mail; empty when none") String email) {

        public static final JsonCodec<Contact> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, Contact value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("name");
                Codecs.STRING.write(out, value.name);
                out.name("phone");
                Codecs.STRING.write(out, value.phone);
                out.name("email");
                Codecs.STRING.write(out, value.email);
                out.endObject();
            }

            @Override
            public Contact read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                String name = null;
                String phone = null;
                String email = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "name" -> name = Codecs.STRING.read(in);
                    case "phone" -> phone = Codecs.STRING.read(in);
                    case "email" -> email = Codecs.STRING.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new Contact(name, phone, email);
            }
        };
    }

    /**
     * What a supplier's registration writes: every field
     *
     * @param name the name, 1 to 80 letters
     * @param cnpj the CNPJ, with or without its punctuation
     * @param contacts its contacts
     * @param leadDays its lead time, 0 to 120 days
     */
    @Schema(description = "What a supplier's registration writes: every field")
    public record SupplierFields(
            @Schema(description = "The name, 1 to 80 letters") String name,
            @Schema(description = "The CNPJ, with or without its punctuation") String cnpj,
            @Schema(description = "Its contacts") List<Contact> contacts,
            @Schema(description = "Its lead time, 0 to 120 days") Integer leadDays) {

        public static final JsonCodec<SupplierFields> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, SupplierFields value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("name");
                Codecs.STRING.write(out, value.name);
                out.name("cnpj");
                Codecs.STRING.write(out, value.cnpj);
                out.name("contacts");
                Codecs.listOf(Contact.CODEC).write(out, value.contacts);
                out.name("leadDays");
                Codecs.INT.write(out, value.leadDays);
                out.endObject();
            }

            @Override
            public SupplierFields read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                String name = null;
                String cnpj = null;
                List<Contact> contacts = List.of();
                Integer leadDays = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "name" -> name = Codecs.STRING.read(in);
                    case "cnpj" -> cnpj = Codecs.STRING.read(in);
                    case "contacts" -> contacts = Codecs.listOf(Contact.CODEC).read(in);
                    case "leadDays" -> leadDays = Codecs.INT.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new SupplierFields(name, cnpj, contacts, leadDays);
            }
        };
    }

    /**
     * A purchase order, with its items and total
     *
     * @param id the order's key
     * @param supplierId its supplier
     * @param unitId the unit it is for
     * @param status where it is
     * @param items its items, in their order
     * @param total the items' cost, in cents
     * @param createdAt when it was made, YYYY-MM-DDTHH:MM
     */
    @Schema(description = "A purchase order, with its items and total")
    public record OrderRow(
            @Schema(description = "The order's key") Long id,
            @Schema(description = "Its supplier") Long supplierId,
            @Schema(description = "The unit it is for") Long unitId,
            @Schema(description = "Where it is") PurchaseOrderStatus status,
            @Schema(description = "Its items, in their order") List<OrderItemRow> items,
            @Schema(description = "The items' cost, in cents") Integer total,
            @Schema(description = "When it was made, YYYY-MM-DDTHH:MM") String createdAt) {

        public static final JsonCodec<OrderRow> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, OrderRow value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("id");
                Codecs.LONG.write(out, value.id);
                out.name("supplierId");
                Codecs.LONG.write(out, value.supplierId);
                out.name("unitId");
                Codecs.LONG.write(out, value.unitId);
                out.name("status");
                PurchaseOrderStatus.CODEC.write(out, value.status);
                out.name("items");
                Codecs.listOf(OrderItemRow.CODEC).write(out, value.items);
                out.name("total");
                Codecs.INT.write(out, value.total);
                out.name("createdAt");
                Codecs.STRING.write(out, value.createdAt);
                out.endObject();
            }

            @Override
            public OrderRow read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                Long id = null;
                Long supplierId = null;
                Long unitId = null;
                PurchaseOrderStatus status = null;
                List<OrderItemRow> items = List.of();
                Integer total = null;
                String createdAt = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "id" -> id = Codecs.LONG.read(in);
                    case "supplierId" -> supplierId = Codecs.LONG.read(in);
                    case "unitId" -> unitId = Codecs.LONG.read(in);
                    case "status" -> status = PurchaseOrderStatus.CODEC.read(in);
                    case "items" -> items = Codecs.listOf(OrderItemRow.CODEC).read(in);
                    case "total" -> total = Codecs.INT.read(in);
                    case "createdAt" -> createdAt = Codecs.STRING.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new OrderRow(id, supplierId, unitId, status, items, total, createdAt);
            }
        };
    }

    /**
     * An item of a purchase order
     *
     * @param productId the product
     * @param productName its name, in the request's language
     * @param sku its SKU
     * @param quantity how many
     * @param cost its unit cost, in cents
     */
    @Schema(description = "An item of a purchase order")
    public record OrderItemRow(
            @Schema(description = "The product") Long productId,
            @Schema(description = "Its name, in the request's language") String productName,
            @Schema(description = "Its SKU") String sku,
            @Schema(description = "How many") Integer quantity,
            @Schema(description = "Its unit cost, in cents") Integer cost) {

        public static final JsonCodec<OrderItemRow> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, OrderItemRow value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("productId");
                Codecs.LONG.write(out, value.productId);
                out.name("productName");
                Codecs.STRING.write(out, value.productName);
                out.name("sku");
                Codecs.STRING.write(out, value.sku);
                out.name("quantity");
                Codecs.INT.write(out, value.quantity);
                out.name("cost");
                Codecs.INT.write(out, value.cost);
                out.endObject();
            }

            @Override
            public OrderItemRow read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                Long productId = null;
                String productName = null;
                String sku = null;
                Integer quantity = null;
                Integer cost = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "productId" -> productId = Codecs.LONG.read(in);
                    case "productName" -> productName = Codecs.STRING.read(in);
                    case "sku" -> sku = Codecs.STRING.read(in);
                    case "quantity" -> quantity = Codecs.INT.read(in);
                    case "cost" -> cost = Codecs.INT.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new OrderItemRow(productId, productName, sku, quantity, cost);
            }
        };
    }

    /**
     * An item an order writes
     *
     * @param productId the product: one of the supplier's
     * @param quantity how many, 1 to 100,000
     * @param cost its unit cost, in cents; null: the product's
     */
    @Schema(description = "An item an order writes")
    public record OrderItemFields(
            @Schema(description = "The product: one of the supplier's") Long productId,
            @Schema(description = "How many, 1 to 100,000") Integer quantity,
            @Schema(description = "Its unit cost, in cents; null: the product's") Integer cost) {

        public static final JsonCodec<OrderItemFields> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, OrderItemFields value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("productId");
                Codecs.LONG.write(out, value.productId);
                out.name("quantity");
                Codecs.INT.write(out, value.quantity);
                out.name("cost");
                Codecs.INT.write(out, value.cost);
                out.endObject();
            }

            @Override
            public OrderItemFields read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                Long productId = null;
                Integer quantity = null;
                Integer cost = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "productId" -> productId = Codecs.LONG.read(in);
                    case "quantity" -> quantity = Codecs.INT.read(in);
                    case "cost" -> cost = Codecs.INT.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new OrderItemFields(productId, quantity, cost);
            }
        };
    }
}
