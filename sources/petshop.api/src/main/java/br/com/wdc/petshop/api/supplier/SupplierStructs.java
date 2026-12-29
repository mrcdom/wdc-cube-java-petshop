package br.com.wdc.petshop.api.supplier;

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
 * What more than one action of the subject {@code supplier} uses: who may change suppliers, its errors, the supplier's
 * row, its purchase orders' rows and what they write.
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

        public static final ParamType<PurchaseOrderStatus> PARAM = ParamType.enumOf(values(),
                PurchaseOrderStatus::valueOf);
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
     * @param id           the supplier's key
     * @param name         the name
     * @param cnpj         the CNPJ, digits only
     * @param contacts     its contacts, in their order
     * @param leadDays     its lead time, in days
     * @param productCount how many products it supplies
     * @param openOrders   how many of its purchase orders are not received
     */
    @Schema(description = "A supplier, with its product and open order counts")
    @JsonRecord
    public record SupplierRow(
            @Schema(description = "The supplier's key") Long id,
            @Schema(description = "The name") String name,
            @Schema(description = "The CNPJ, digits only") String cnpj,
            @Schema(description = "Its contacts, in their order") List<Contact> contacts,
            @Schema(description = "Its lead time, in days") Integer leadDays,
            @Schema(description = "How many products it supplies") Integer productCount,
            @Schema(description = "How many of its purchase orders are not received") Integer openOrders) {

        public static final JsonCodec<SupplierRow> CODEC = SupplierStructsSupplierRowCodec.INSTANCE;
    }

    /**
     * A contact at a supplier
     *
     * @param name  the name, 1 to 60 letters
     * @param phone the phone, digits only; empty when none
     * @param email the e-mail; empty when none
     */
    @Schema(description = "A contact at a supplier")
    @JsonRecord
    public record Contact(
            @Schema(description = "The name, 1 to 60 letters") String name,
            @Schema(description = "The phone, digits only; empty when none") String phone,
            @Schema(description = "The e-mail; empty when none") String email) {

        public static final JsonCodec<Contact> CODEC = SupplierStructsContactCodec.INSTANCE;
    }

    /**
     * What a supplier's registration writes: every field
     *
     * @param name     the name, 1 to 80 letters
     * @param cnpj     the CNPJ, with or without its punctuation
     * @param contacts its contacts
     * @param leadDays its lead time, 0 to 120 days
     */
    @Schema(description = "What a supplier's registration writes: every field")
    @JsonRecord
    public record SupplierFields(
            @Schema(description = "The name, 1 to 80 letters") String name,
            @Schema(description = "The CNPJ, with or without its punctuation") String cnpj,
            @Schema(description = "Its contacts") List<Contact> contacts,
            @Schema(description = "Its lead time, 0 to 120 days") Integer leadDays) {

        public static final JsonCodec<SupplierFields> CODEC = SupplierStructsSupplierFieldsCodec.INSTANCE;
    }

    /**
     * A purchase order, with its items and total
     *
     * @param id         the order's key
     * @param supplierId its supplier
     * @param unitId     the unit it is for
     * @param status     where it is
     * @param items      its items, in their order
     * @param total      the items' cost, in cents
     * @param createdAt  when it was made, YYYY-MM-DDTHH:MM
     */
    @Schema(description = "A purchase order, with its items and total")
    @JsonRecord
    public record OrderRow(
            @Schema(description = "The order's key") Long id,
            @Schema(description = "Its supplier") Long supplierId,
            @Schema(description = "The unit it is for") Long unitId,
            @Schema(description = "Where it is") PurchaseOrderStatus status,
            @Schema(description = "Its items, in their order") List<OrderItemRow> items,
            @Schema(description = "The items' cost, in cents") Integer total,
            @Schema(description = "When it was made, YYYY-MM-DDTHH:MM") String createdAt) {

        public static final JsonCodec<OrderRow> CODEC = SupplierStructsOrderRowCodec.INSTANCE;
    }

    /**
     * An item of a purchase order
     *
     * @param productId   the product
     * @param productName its name, in the request's language
     * @param sku         its SKU
     * @param quantity    how many
     * @param cost        its unit cost, in cents
     */
    @Schema(description = "An item of a purchase order")
    @JsonRecord
    public record OrderItemRow(
            @Schema(description = "The product") Long productId,
            @Schema(description = "Its name, in the request's language") String productName,
            @Schema(description = "Its SKU") String sku,
            @Schema(description = "How many") Integer quantity,
            @Schema(description = "Its unit cost, in cents") Integer cost) {

        public static final JsonCodec<OrderItemRow> CODEC = SupplierStructsOrderItemRowCodec.INSTANCE;
    }

    /**
     * An item an order writes
     *
     * @param productId the product: one of the supplier's
     * @param quantity  how many, 1 to 100,000
     * @param cost      its unit cost, in cents; null: the product's
     */
    @Schema(description = "An item an order writes")
    @JsonRecord
    public record OrderItemFields(
            @Schema(description = "The product: one of the supplier's") Long productId,
            @Schema(description = "How many, 1 to 100,000") Integer quantity,
            @Schema(description = "Its unit cost, in cents; null: the product's") Integer cost) {

        public static final JsonCodec<OrderItemFields> CODEC = SupplierStructsOrderItemFieldsCodec.INSTANCE;
    }
}
