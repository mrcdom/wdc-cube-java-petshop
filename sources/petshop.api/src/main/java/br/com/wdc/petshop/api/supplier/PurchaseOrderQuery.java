package br.com.wdc.petshop.api.supplier;

import java.util.List;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionParam;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.framework.api.ParamType;
import br.com.wdc.petshop.api.supplier.SupplierStructs.OrderRow;

/** A supplier's purchase orders, the most recent first, with their products' names and their totals. */
public final class PurchaseOrderQuery implements ApiAction<PurchaseOrderQuery.Outcome> {

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final Long supplierId;

    public PurchaseOrderQuery() {
        this(null);
    }

    private PurchaseOrderQuery(Long supplierId) {
        this.supplierId = supplierId;
    }

    /** The supplier. */
    public PurchaseOrderQuery withSupplierId(Long supplierId) {
        return new PurchaseOrderQuery(supplierId);
    }

    public Long supplierId() {
        return supplierId;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param orders the orders
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(List<OrderRow> orders, ApiTiming timing) {
    }

    /** {@code GET /suppliers/{supplierId}/purchase-orders}. */
    public static final class Contract extends ActionContract<PurchaseOrderQuery, List<OrderRow>, Outcome> {

        private final ActionParam<Long> supplierId = path("supplierId", ParamType.LONG, "The supplier");

        private Contract() {
            super(HttpMethod.GET, "/suppliers/{supplierId}/purchase-orders", "supplier",
                    "A supplier's purchase orders",
                    ActionAnswer.listOf(OrderRow.CODEC, OrderRow.class),
                    SupplierStructs.Error.SUPPLIER_NOT_FOUND);
        }

        @Override
        protected void write(ActionRequest request, PurchaseOrderQuery action) {
            request.set(this.supplierId, action.supplierId());
        }

        @Override
        protected PurchaseOrderQuery read(ActionRequest request) {
            return new PurchaseOrderQuery()
                    .withSupplierId(request.get(this.supplierId));
        }

        @Override
        protected Outcome outcome(ApiReply<List<OrderRow>> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
