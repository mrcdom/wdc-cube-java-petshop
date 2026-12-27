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
import br.com.wdc.petshop.api.sale.SaleStructs.SaleDetail;

/** A sale of the user's units, with its items. */
public final class SaleGet implements ApiAction<SaleGet.Outcome> {

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    /**
     * What it answers.
     *
     * @param sale the sale
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(SaleDetail sale, ApiTiming timing) {
    }

    private final Long saleId;

    public SaleGet() {
        this(null);
    }

    private SaleGet(Long saleId) {
        this.saleId = saleId;
    }

    /** The sale. */
    public SaleGet withSaleId(Long saleId) {
        return new SaleGet(saleId);
    }

    public Long saleId() {
        return saleId;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /** {@code GET /sales/{saleId}}. */
    public static final class Contract extends ActionContract<SaleGet, SaleDetail, Outcome> {

        private final ActionParam<Long> saleId = path("saleId", ParamType.LONG, "The sale");

        private Contract() {
            super(HttpMethod.GET, "/sales/{saleId}", "sale",
                    "A sale",
                    ActionAnswer.of(SaleDetail.CODEC, SaleDetail.class),
                    SaleStructs.Error.SALE_NOT_FOUND);
        }

        @Override
        protected void write(ActionRequest request, SaleGet action) {
            request.set(this.saleId, action.saleId());
        }

        @Override
        protected SaleGet read(ActionRequest request) {
            return new SaleGet()
                    .withSaleId(request.get(this.saleId));
        }

        @Override
        protected Outcome outcome(ApiReply<SaleDetail> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
