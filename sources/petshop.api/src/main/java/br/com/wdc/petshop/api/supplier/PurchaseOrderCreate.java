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
import br.com.wdc.petshop.api.user.UserStructs.Profile;
import io.swagger.v3.oas.annotations.media.Schema;

/** A draft purchase order to a supplier, for one of the user's units (profile MANAGER). */
public final class PurchaseOrderCreate implements ApiAction<PurchaseOrderCreate.Outcome> {

    /** Who may carry it out. */
    public static final Set<String> ROLES = Profile.roles(SupplierStructs.WRITERS);

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final Long supplierId;

    private final NewOrder order;

    public PurchaseOrderCreate() {
        this(null, null);
    }

    private PurchaseOrderCreate(Long supplierId, NewOrder order) {
        this.supplierId = supplierId;
        this.order = order;
    }

    /** The supplier. */
    public PurchaseOrderCreate withSupplierId(Long supplierId) {
        return new PurchaseOrderCreate(supplierId, order);
    }

    public Long supplierId() {
        return supplierId;
    }

    /** The order. */
    public PurchaseOrderCreate withOrder(NewOrder order) {
        return new PurchaseOrderCreate(supplierId, order);
    }

    public NewOrder order() {
        return order;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param order the order drafted
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(OrderRow order, ApiTiming timing) {
    }

    /**
     * What a new purchase order writes
     *
     * @param unitId the unit it is for: one of the user's
     * @param items its items
     */
    @Schema(description = "What a new purchase order writes")
    public record NewOrder(
            @Schema(description = "The unit it is for: one of the user's") Long unitId,
            @Schema(description = "Its items") List<OrderItemFields> items) {

        public static final JsonCodec<NewOrder> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, NewOrder value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("unitId");
                Codecs.LONG.write(out, value.unitId);
                out.name("items");
                Codecs.listOf(OrderItemFields.CODEC).write(out, value.items);
                out.endObject();
            }

            @Override
            public NewOrder read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                Long unitId = null;
                List<OrderItemFields> items = List.of();
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "unitId" -> unitId = Codecs.LONG.read(in);
                    case "items" -> items = Codecs.listOf(OrderItemFields.CODEC).read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new NewOrder(unitId, items);
            }
        };
    }

    /** {@code POST /suppliers/{supplierId}/purchase-orders}. */
    public static final class Contract extends ActionContract<PurchaseOrderCreate, OrderRow, Outcome> {

        private final ActionParam<Long> supplierId = path("supplierId", ParamType.LONG, "The supplier");
        private final ActionBody<NewOrder> order = body(NewOrder.CODEC, NewOrder.class, "The order");

        private Contract() {
            super(HttpMethod.POST, "/suppliers/{supplierId}/purchase-orders", "supplier",
                    "Drafts a purchase order (profile MANAGER)",
                    ActionAnswer.of(OrderRow.CODEC, OrderRow.class),
                    Api.Error.FORBIDDEN,
                    SupplierStructs.Error.SUPPLIER_NOT_FOUND,
                    SupplierStructs.Error.UNIT_MISSING,
                    SupplierStructs.Error.PRODUCT_MISSING,
                    SupplierStructs.Error.PRODUCT_NOT_OF_SUPPLIER,
                    SupplierStructs.Error.INVALID_QUANTITY);
        }

        @Override
        protected void write(ActionRequest request, PurchaseOrderCreate action) {
            request.set(this.supplierId, action.supplierId());
            request.setBody(this.order, action.order());
        }

        @Override
        protected PurchaseOrderCreate read(ActionRequest request) {
            return new PurchaseOrderCreate()
                    .withSupplierId(request.get(this.supplierId))
                    .withOrder(request.body(this.order));
        }

        @Override
        protected Outcome outcome(ApiReply<OrderRow> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
