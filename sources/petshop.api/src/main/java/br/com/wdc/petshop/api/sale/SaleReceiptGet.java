package br.com.wdc.petshop.api.sale;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionParam;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.framework.api.ParamType;

/** A sale's receipt: a whole HTML document, in the request's language. */
public final class SaleReceiptGet implements ApiAction<SaleReceiptGet.Outcome> {

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    /**
     * What it answers.
     *
     * @param receipt the HTML, in UTF-8
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(byte[] receipt, ApiTiming timing) {
    }

    private final Long saleId;

    public SaleReceiptGet() {
        this(null);
    }

    private SaleReceiptGet(Long saleId) {
        this.saleId = saleId;
    }

    /** The sale. */
    public SaleReceiptGet withSaleId(Long saleId) {
        return new SaleReceiptGet(saleId);
    }

    public Long saleId() {
        return saleId;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /** {@code GET /sales/{saleId}/receipt}. */
    public static final class Contract extends ActionContract<SaleReceiptGet, byte[], Outcome> {

        private final ActionParam<Long> saleId = path("saleId", ParamType.LONG, "The sale");

        private Contract() {
            super(HttpMethod.GET, "/sales/{saleId}/receipt", "sale",
                    "A sale's receipt (HTML)",
                    ActionAnswer.bytes(),
                    SaleStructs.Error.SALE_NOT_FOUND);
        }

        @Override
        protected void write(ActionRequest request, SaleReceiptGet action) {
            request.set(this.saleId, action.saleId());
        }

        @Override
        protected SaleReceiptGet read(ActionRequest request) {
            return new SaleReceiptGet()
                    .withSaleId(request.get(this.saleId));
        }

        @Override
        protected Outcome outcome(ApiReply<byte[]> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
