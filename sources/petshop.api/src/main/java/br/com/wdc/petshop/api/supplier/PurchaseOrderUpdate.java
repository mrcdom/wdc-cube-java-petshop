package br.com.wdc.petshop.api.supplier;

import java.util.List;
import java.util.Set;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionBody;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionParam;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.Api;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.Codecs;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.framework.api.JsonCodec;
import br.com.wdc.framework.api.ParamType;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectInput;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectOutput;
import br.com.wdc.petshop.api.supplier.SupplierStructs.OrderItemFields;
import br.com.wdc.petshop.api.supplier.SupplierStructs.OrderRow;
import br.com.wdc.petshop.api.supplier.SupplierStructs.PurchaseOrderStatus;
import br.com.wdc.petshop.api.user.UserStructs.Profile;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Changes a purchase order (profile MANAGER): its status only moves forward, its items change only in a draft; once
 * received, its items go into the stock of its unit.
 */
public final class PurchaseOrderUpdate implements ApiAction<PurchaseOrderUpdate.Outcome> {

    /** Who may carry it out. */
    public static final Set<String> ROLES = Profile.roles(SupplierStructs.WRITERS);

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final Long supplierId;

    private final Long orderId;

    private final OrderChanges changes;

    public PurchaseOrderUpdate() {
        this(null, null, null);
    }

    private PurchaseOrderUpdate(Long supplierId, Long orderId, OrderChanges changes) {
        this.supplierId = supplierId;
        this.orderId = orderId;
        this.changes = changes;
    }

    /** The supplier. */
    public PurchaseOrderUpdate withSupplierId(Long supplierId) {
        return new PurchaseOrderUpdate(supplierId, orderId, changes);
    }

    public Long supplierId() {
        return supplierId;
    }

    /** The order. */
    public PurchaseOrderUpdate withOrderId(Long orderId) {
        return new PurchaseOrderUpdate(supplierId, orderId, changes);
    }

    public Long orderId() {
        return orderId;
    }

    /** The changes. */
    public PurchaseOrderUpdate withChanges(OrderChanges changes) {
        return new PurchaseOrderUpdate(supplierId, orderId, changes);
    }

    public OrderChanges changes() {
        return changes;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param order the order as it now stands
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(OrderRow order, ApiTiming timing) {
    }

    /**
     * What a purchase order's change writes
     *
     * @param status the new status, not before the order's; null: the same
     * @param items the items, a draft's only; null: the same
     */
    @Schema(description = "What a purchase order's change writes")
    public record OrderChanges(
            @Schema(description = "The new status, not before the order's; null: the same")
                    PurchaseOrderStatus status,
            @Schema(description = "The items, a draft's only; null: the same") List<OrderItemFields> items) {

        // by hand, not generated (framework ADR 0134): an items' null is "the same", where a generated codec reads it
        // as an empty list
        public static final JsonCodec<OrderChanges> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, OrderChanges value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("status");
                PurchaseOrderStatus.CODEC.write(out, value.status);
                out.name("items");
                Codecs.listOf(OrderItemFields.CODEC).write(out, value.items);
                out.endObject();
            }

            @Override
            public OrderChanges read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                PurchaseOrderStatus status = null;
                List<OrderItemFields> items = List.of();
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "status" -> status = PurchaseOrderStatus.CODEC.read(in);
                    case "items" -> items = Codecs.listOf(OrderItemFields.CODEC).read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new OrderChanges(status, items);
            }
        };
    }

    /** {@code PUT /suppliers/{supplierId}/purchase-orders/{orderId}}. */
    public static final class Contract extends ActionContract<PurchaseOrderUpdate, OrderRow, Outcome> {

        private final ActionParam<Long> supplierId = path("supplierId", ParamType.LONG, "The supplier");
        private final ActionParam<Long> orderId = path("orderId", ParamType.LONG, "The order");
        private final ActionBody<OrderChanges> changes = body(OrderChanges.CODEC, OrderChanges.class, "The changes");

        private Contract() {
            super(HttpMethod.PUT, "/suppliers/{supplierId}/purchase-orders/{orderId}", "supplier",
                    "Changes a purchase order (profile MANAGER)",
                    ActionAnswer.of(OrderRow.CODEC, OrderRow.class),
                    Api.Error.FORBIDDEN,
                    SupplierStructs.Error.SUPPLIER_NOT_FOUND,
                    SupplierStructs.Error.ORDER_NOT_FOUND,
                    SupplierStructs.Error.ORDER_BACK,
                    SupplierStructs.Error.ORDER_ITEMS,
                    SupplierStructs.Error.PRODUCT_MISSING,
                    SupplierStructs.Error.PRODUCT_NOT_OF_SUPPLIER,
                    SupplierStructs.Error.INVALID_QUANTITY);
        }

        @Override
        protected void write(ActionRequest request, PurchaseOrderUpdate action) {
            request.set(this.supplierId, action.supplierId());
            request.set(this.orderId, action.orderId());
            request.setBody(this.changes, action.changes());
        }

        @Override
        protected PurchaseOrderUpdate read(ActionRequest request) {
            return new PurchaseOrderUpdate()
                    .withSupplierId(request.get(this.supplierId))
                    .withOrderId(request.get(this.orderId))
                    .withChanges(request.body(this.changes));
        }

        @Override
        protected Outcome outcome(ApiReply<OrderRow> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
