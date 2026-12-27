package br.com.wdc.petshop.api.supplier;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionParam;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.framework.api.ParamType;
import br.com.wdc.petshop.api.supplier.SupplierStructs.SupplierRow;

/** A supplier, with its contacts and its product and open order counts. */
public final class SupplierGet implements ApiAction<SupplierGet.Outcome> {

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    /**
     * What it answers.
     *
     * @param supplier the supplier
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(SupplierRow supplier, ApiTiming timing) {
    }

    private final Long supplierId;

    public SupplierGet() {
        this(null);
    }

    private SupplierGet(Long supplierId) {
        this.supplierId = supplierId;
    }

    /** The supplier. */
    public SupplierGet withSupplierId(Long supplierId) {
        return new SupplierGet(supplierId);
    }

    public Long supplierId() {
        return supplierId;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /** {@code GET /suppliers/{supplierId}}. */
    public static final class Contract extends ActionContract<SupplierGet, SupplierRow, Outcome> {

        private final ActionParam<Long> supplierId = path("supplierId", ParamType.LONG, "The supplier");

        private Contract() {
            super(HttpMethod.GET, "/suppliers/{supplierId}", "supplier",
                    "A supplier",
                    ActionAnswer.of(SupplierRow.CODEC, SupplierRow.class),
                    SupplierStructs.Error.SUPPLIER_NOT_FOUND);
        }

        @Override
        protected void write(ActionRequest request, SupplierGet action) {
            request.set(this.supplierId, action.supplierId());
        }

        @Override
        protected SupplierGet read(ActionRequest request) {
            return new SupplierGet()
                    .withSupplierId(request.get(this.supplierId));
        }

        @Override
        protected Outcome outcome(ApiReply<SupplierRow> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
