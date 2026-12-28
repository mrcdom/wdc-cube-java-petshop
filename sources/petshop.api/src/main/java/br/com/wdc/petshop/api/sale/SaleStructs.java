package br.com.wdc.petshop.api.sale;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import br.com.wdc.framework.api.ApiError;
import br.com.wdc.framework.api.Codecs;
import br.com.wdc.framework.api.JsonCodec;
import br.com.wdc.framework.api.ParamType;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectInput;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectOutput;
import br.com.wdc.petshop.api.pet.PetStructs.AnimalSize;
import br.com.wdc.petshop.api.user.UserStructs.Profile;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * What more than one action of the subject {@code sale} uses: its errors, the periods, a sale's summary and its detail.
 */
public final class SaleStructs {

    /** Who sells: opens, changes, pays and cancels drafts. */
    public static final Set<Profile> SELLERS = Set.of(Profile.MANAGER, Profile.RECEPTIONIST, Profile.CASHIER);

    /** Who cancels sales: a draft; a paid sale only {@link #REFUNDERS}. */
    public static final Set<Profile> CANCELLERS = SELLERS;

    /** Who refunds a paid sale. */
    public static final Set<Profile> REFUNDERS = Set.of(Profile.MANAGER);


    private SaleStructs() {
    }

    /** The fields a list of sales orders by: the criteria's fields of the same names. */
    public enum SaleSort {

        /** Its id. */
        ID,

        /** When it was made. */
        AT,

        /** Its total. */
        TOTAL,

        /** Its seller's name. */
        SELLER_NAME,

        /** Its customer's name. */
        CUSTOMER_NAME,

        /** Its unit's name. */
        UNIT_NAME,

        /** How many items it has. */
        ITEM_COUNT,

        /** Where it is. */
        STATUS;
    }

    /** The days a list of sales covers, from today back. */
    @Schema(description = "The days a list of sales covers, from today back")
    public enum SalePeriod {

        /** Today. */
        TODAY,

        /** The last 7 days, today included. */
        DAYS7,

        /** The last 30 days, today included. */
        DAYS30,

        /** The month so far. */
        MONTH,

        /** The last 90 days, today included. */
        DAYS90,

        /** The last 6 months, today included. */
        MONTHS6;

        public static final JsonCodec<SalePeriod> CODEC = Codecs.enumOf(SalePeriod::valueOf);

        public static final ParamType<SalePeriod> PARAM = ParamType.enumOf(values(), SalePeriod::valueOf);

        /** Its first day, the period ending {@code today}. */
        public LocalDate firstDay(LocalDate today) {
            return switch (this) {
            case TODAY -> today;
            case DAYS7 -> today.minusDays(6);
            case DAYS30 -> today.minusDays(29);
            case MONTH -> today.withDayOfMonth(1);
            case DAYS90 -> today.minusDays(89);
            case MONTHS6 -> today.minusDays(182);
            };
        }
    }

    /** What a sale's item is. */
    @Schema(description = "What a sale's item is")
    public enum SaleItemKind {

        /** A product. */
        PRODUCT,

        /** A service. */
        SERVICE;

        public static final JsonCodec<SaleItemKind> CODEC = Codecs.enumOf(SaleItemKind::valueOf);

        public static final ParamType<SaleItemKind> PARAM = ParamType.enumOf(values(), SaleItemKind::valueOf);
    }

    /** How a sale is paid. */
    @Schema(description = "How a sale is paid")
    public enum PaymentMethod {

        /** In cash. */
        CASH,

        /** By Pix. */
        PIX,

        /** By debit card. */
        DEBIT,

        /** By credit card, in installments. */
        CREDIT,

        /** On the customer's account. */
        ON_ACCOUNT;

        public static final JsonCodec<PaymentMethod> CODEC = Codecs.enumOf(PaymentMethod::valueOf);

        public static final ParamType<PaymentMethod> PARAM = ParamType.enumOf(values(), PaymentMethod::valueOf);
    }

    /** Where a sale is. */
    @Schema(description = "Where a sale is")
    public enum SaleStatus {

        /** At the counter, not paid. */
        DRAFT,

        /** Paid. */
        PAID,

        /** A draft discarded, or a paid sale refunded. */
        CANCELLED;

        public static final JsonCodec<SaleStatus> CODEC = Codecs.enumOf(SaleStatus::valueOf);

        public static final ParamType<SaleStatus> PARAM = ParamType.enumOf(values(), SaleStatus::valueOf);
    }

    /** The failures of the subject {@code sale}. */
    public enum Error implements ApiError {

        /** No such sale in the user's units. */
        SALE_NOT_FOUND(404, "No such sale."),

        /** A unit not among the user's. */
        UNIT_NOT_YOURS(403, "The unit is not one of the user's."),

        /** The sale is cancelled already. */
        ALREADY_CANCELLED(409, "The sale is already cancelled."),

        /** A refund by someone not a manager. */
        CANCEL_MANAGER_ONLY(403, "Only a manager refunds a paid sale."),

        /** A customer that does not exist. */
        CUSTOMER_MISSING(400, "The customer does not exist."),

        /** A product that does not exist, or is inactive. */
        PRODUCT_MISSING(400, "The product does not exist or is not sold."),

        /** A service that does not exist. */
        SERVICE_MISSING(400, "The service does not exist."),

        /** A discount over the item's price times its quantity. */
        DISCOUNT_TOO_HIGH(400, "A discount is more than its item."),

        /** Items or the customer changed outside a draft. */
        DRAFT_ONLY(409, "Only a draft changes."),

        /** A payment of a sale no longer a draft. */
        ALREADY_CLOSED(409, "The sale is paid or cancelled already."),

        /** A payment of a sale with no items. */
        NO_ITEMS(409, "The sale has no items."),

        /** Installments with a method other than credit. */
        INSTALLMENTS_CREDIT(400, "Installments only on credit."),

        /** A payment with no payments. */
        PAYMENT_REQUIRED(400, "The payment is missing."),

        /** Payments whose sum is not the total (its params {@code paid} and {@code total}). */
        PAYMENT_SUM(400, "The payments' sum is not the total."),

        /** Store credit for a sale with no customer. */
        CREDIT_NEEDS_CUSTOMER(400, "Store credit needs the customer."),

        /** A payment with no register open today at the unit. */
        REGISTER_CLOSED(409, "No cash register is open today at the unit."),

        /** An item short of stock (its params {@code item} and {@code quantity}). */
        STOCK_SHORT(409, "Not enough stock of an item."),

        /** A card declined by the issuer (the demo: an amount ending in 13 cents). */
        CARD_DECLINED(402, "The card was declined.");

        private final int status;

        private final String message;

        Error(int status, String message) {
            this.status = status;
            this.message = message;
        }

        @Override
        public String subject() {
            return "sale";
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
     * A sale, with its seller's, customer's and unit's names
     *
     * @param id the sale's key
     * @param unitId its unit
     * @param unitName its unit's name
     * @param sellerId its seller
     * @param sellerName its seller's name
     * @param customerId its customer; null for none
     * @param customerName its customer's name; empty for none
     * @param status where it is
     * @param total the total, in cents
     * @param at when it was made, YYYY-MM-DDTHH:MM
     * @param itemCount the sum of its items' quantities
     * @param payments its payments, in their order
     * @param methods the methods used, each once
     */
    @Schema(description = "A sale, with its seller's, customer's and unit's names")
    public record SaleSummary(
            @Schema(description = "The sale's key") Long id,
            @Schema(description = "Its unit") Long unitId,
            @Schema(description = "Its unit's name") String unitName,
            @Schema(description = "Its seller") Long sellerId,
            @Schema(description = "Its seller's name") String sellerName,
            @Schema(description = "Its customer; null for none") Long customerId,
            @Schema(description = "Its customer's name; empty for none") String customerName,
            @Schema(description = "Where it is") SaleStatus status,
            @Schema(description = "The total, in cents") Integer total,
            @Schema(description = "When it was made, YYYY-MM-DDTHH:MM") String at,
            @Schema(description = "The sum of its items' quantities") Integer itemCount,
            @Schema(description = "Its payments, in their order") List<Payment> payments,
            @Schema(description = "The methods used, each once") List<PaymentMethod> methods) {

        public static final JsonCodec<SaleSummary> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, SaleSummary value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("id");
                Codecs.LONG.write(out, value.id);
                out.name("unitId");
                Codecs.LONG.write(out, value.unitId);
                out.name("unitName");
                Codecs.STRING.write(out, value.unitName);
                out.name("sellerId");
                Codecs.LONG.write(out, value.sellerId);
                out.name("sellerName");
                Codecs.STRING.write(out, value.sellerName);
                out.name("customerId");
                Codecs.LONG.write(out, value.customerId);
                out.name("customerName");
                Codecs.STRING.write(out, value.customerName);
                out.name("status");
                SaleStatus.CODEC.write(out, value.status);
                out.name("total");
                Codecs.INT.write(out, value.total);
                out.name("at");
                Codecs.STRING.write(out, value.at);
                out.name("itemCount");
                Codecs.INT.write(out, value.itemCount);
                out.name("payments");
                Codecs.listOf(Payment.CODEC).write(out, value.payments);
                out.name("methods");
                Codecs.listOf(PaymentMethod.CODEC).write(out, value.methods);
                out.endObject();
            }

            @Override
            public SaleSummary read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                Long id = null;
                Long unitId = null;
                String unitName = null;
                Long sellerId = null;
                String sellerName = null;
                Long customerId = null;
                String customerName = null;
                SaleStatus status = null;
                Integer total = null;
                String at = null;
                Integer itemCount = null;
                List<Payment> payments = List.of();
                List<PaymentMethod> methods = List.of();
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "id" -> id = Codecs.LONG.read(in);
                    case "unitId" -> unitId = Codecs.LONG.read(in);
                    case "unitName" -> unitName = Codecs.STRING.read(in);
                    case "sellerId" -> sellerId = Codecs.LONG.read(in);
                    case "sellerName" -> sellerName = Codecs.STRING.read(in);
                    case "customerId" -> customerId = Codecs.LONG.read(in);
                    case "customerName" -> customerName = Codecs.STRING.read(in);
                    case "status" -> status = SaleStatus.CODEC.read(in);
                    case "total" -> total = Codecs.INT.read(in);
                    case "at" -> at = Codecs.STRING.read(in);
                    case "itemCount" -> itemCount = Codecs.INT.read(in);
                    case "payments" -> payments = Codecs.listOf(Payment.CODEC).read(in);
                    case "methods" -> methods = Codecs.listOf(PaymentMethod.CODEC).read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new SaleSummary(id, unitId, unitName, sellerId, sellerName, customerId, customerName, status,
                        total, at, itemCount, payments, methods);
            }
        };
    }

    /**
     * A payment of a sale
     *
     * @param method the method
     * @param amount the amount, in cents
     * @param installments in how many installments
     */
    @Schema(description = "A payment of a sale")
    public record Payment(
            @Schema(description = "The method") PaymentMethod method,
            @Schema(description = "The amount, in cents") Integer amount,
            @Schema(description = "In how many installments") Integer installments) {

        public static final JsonCodec<Payment> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, Payment value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("method");
                PaymentMethod.CODEC.write(out, value.method);
                out.name("amount");
                Codecs.INT.write(out, value.amount);
                out.name("installments");
                Codecs.INT.write(out, value.installments);
                out.endObject();
            }

            @Override
            public Payment read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                PaymentMethod method = null;
                Integer amount = null;
                Integer installments = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "method" -> method = PaymentMethod.CODEC.read(in);
                    case "amount" -> amount = Codecs.INT.read(in);
                    case "installments" -> installments = Codecs.INT.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new Payment(method, amount, installments);
            }
        };
    }

    /**
     * A sale and its items
     *
     * @param sale the sale
     * @param items its items, in their order
     */
    @Schema(description = "A sale and its items")
    public record SaleDetail(
            @Schema(description = "The sale") SaleSummary sale,
            @Schema(description = "Its items, in their order") List<SaleItemDetail> items) {

        public static final JsonCodec<SaleDetail> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, SaleDetail value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("sale");
                SaleSummary.CODEC.write(out, value.sale);
                out.name("items");
                Codecs.listOf(SaleItemDetail.CODEC).write(out, value.items);
                out.endObject();
            }

            @Override
            public SaleDetail read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                SaleSummary sale = null;
                List<SaleItemDetail> items = List.of();
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "sale" -> sale = SaleSummary.CODEC.read(in);
                    case "items" -> items = Codecs.listOf(SaleItemDetail.CODEC).read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new SaleDetail(sale, items);
            }
        };
    }

    /**
     * An item of a sale
     *
     * @param kind what it is
     * @param refId the product or the service
     * @param name its name, in the request's language
     * @param quantity how many
     * @param price the unit price, in cents
     * @param discount the discount, in cents
     * @param subtotal price times quantity less the discount, in cents
     */
    @Schema(description = "An item of a sale")
    public record SaleItemDetail(
            @Schema(description = "What it is") SaleItemKind kind,
            @Schema(description = "The product or the service") Long refId,
            @Schema(description = "Its name, in the request's language") String name,
            @Schema(description = "How many") Integer quantity,
            @Schema(description = "The unit price, in cents") Integer price,
            @Schema(description = "The discount, in cents") Integer discount,
            @Schema(description = "Price times quantity less the discount, in cents") Integer subtotal) {

        public static final JsonCodec<SaleItemDetail> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, SaleItemDetail value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("kind");
                SaleItemKind.CODEC.write(out, value.kind);
                out.name("refId");
                Codecs.LONG.write(out, value.refId);
                out.name("name");
                Codecs.STRING.write(out, value.name);
                out.name("quantity");
                Codecs.INT.write(out, value.quantity);
                out.name("price");
                Codecs.INT.write(out, value.price);
                out.name("discount");
                Codecs.INT.write(out, value.discount);
                out.name("subtotal");
                Codecs.INT.write(out, value.subtotal);
                out.endObject();
            }

            @Override
            public SaleItemDetail read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                SaleItemKind kind = null;
                Long refId = null;
                String name = null;
                Integer quantity = null;
                Integer price = null;
                Integer discount = null;
                Integer subtotal = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "kind" -> kind = SaleItemKind.CODEC.read(in);
                    case "refId" -> refId = Codecs.LONG.read(in);
                    case "name" -> name = Codecs.STRING.read(in);
                    case "quantity" -> quantity = Codecs.INT.read(in);
                    case "price" -> price = Codecs.INT.read(in);
                    case "discount" -> discount = Codecs.INT.read(in);
                    case "subtotal" -> subtotal = Codecs.INT.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new SaleItemDetail(kind, refId, name, quantity, price, discount, subtotal);
            }
        };
    }

    /**
     * An item a draft writes: its price is the catalog's
     *
     * @param kind what it is
     * @param refId the product or the service
     * @param quantity how many, 1 to 999
     * @param discount the discount, in cents; null: none
     * @param size a service's size, whose price it takes; null: the price it had at the same position, or M's
             whose price it takes; null: the price it had at the same position, or M's
     */
    @Schema(description = "An item a draft writes: its price is the catalog's")
    public record SaleItemInput(
            @Schema(description = "What it is") SaleItemKind kind,
            @Schema(description = "The product or the service") Long refId,
            @Schema(description = "How many, 1 to 999") Integer quantity,
            @Schema(description = "The discount, in cents; null: none") Integer discount,
            @Schema(description = "A service's size, whose price it takes; null: the price it had at the same position, or M's") AnimalSize size) {

        public static final JsonCodec<SaleItemInput> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, SaleItemInput value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("kind");
                SaleItemKind.CODEC.write(out, value.kind);
                out.name("refId");
                Codecs.LONG.write(out, value.refId);
                out.name("quantity");
                Codecs.INT.write(out, value.quantity);
                out.name("discount");
                Codecs.INT.write(out, value.discount);
                out.name("size");
                AnimalSize.CODEC.write(out, value.size);
                out.endObject();
            }

            @Override
            public SaleItemInput read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                SaleItemKind kind = null;
                Long refId = null;
                Integer quantity = null;
                Integer discount = null;
                AnimalSize size = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "kind" -> kind = SaleItemKind.CODEC.read(in);
                    case "refId" -> refId = Codecs.LONG.read(in);
                    case "quantity" -> quantity = Codecs.INT.read(in);
                    case "discount" -> discount = Codecs.INT.read(in);
                    case "size" -> size = AnimalSize.CODEC.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new SaleItemInput(kind, refId, quantity, discount, size);
            }
        };
    }
}
