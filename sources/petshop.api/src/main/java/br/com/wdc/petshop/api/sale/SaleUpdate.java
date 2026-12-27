package br.com.wdc.petshop.api.sale;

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
import br.com.wdc.petshop.api.sale.SaleStructs.SaleDetail;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Changes a sale (profiles MANAGER, RECEPTIONIST or CASHIER): cancels it; a paid sale, refunded by a manager alone,
 * gives its products back to the stock and its store credit back to the customer.
 */
public final class SaleUpdate implements ApiAction<SaleUpdate.Outcome> {

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    /** Who may carry it out. */
    public static final Set<String> ROLES = SaleStructs.CANCELLERS;

    /**
     * What it answers.
     *
     * @param sale the sale as it now stands
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(SaleDetail sale, ApiTiming timing) {
    }

    private final Long saleId;

    private final SaleChanges changes;

    public SaleUpdate() {
        this(null, null);
    }

    private SaleUpdate(Long saleId, SaleChanges changes) {
        this.saleId = saleId;
        this.changes = changes;
    }

    /** The sale. */
    public SaleUpdate withSaleId(Long saleId) {
        return new SaleUpdate(saleId, changes);
    }

    /** The changes. */
    public SaleUpdate withChanges(SaleChanges changes) {
        return new SaleUpdate(saleId, changes);
    }

    public Long saleId() {
        return saleId;
    }

    public SaleChanges changes() {
        return changes;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /** {@code PATCH /sales/{saleId}}. */
    public static final class Contract extends ActionContract<SaleUpdate, SaleDetail, Outcome> {

        private final ActionParam<Long> saleId = path("saleId", ParamType.LONG, "The sale");
        private final ActionBody<SaleChanges> changes = body(SaleChanges.CODEC, SaleChanges.class, "The changes");

        private Contract() {
            super(HttpMethod.PATCH, "/sales/{saleId}", "sale",
                    "Changes a sale (profiles MANAGER, RECEPTIONIST or CASHIER)",
                    ActionAnswer.of(SaleDetail.CODEC, SaleDetail.class),
                    Api.Error.FORBIDDEN,
                    SaleStructs.Error.SALE_NOT_FOUND,
                    SaleStructs.Error.ALREADY_CANCELLED,
                    SaleStructs.Error.CANCEL_MANAGER_ONLY);
        }

        @Override
        protected void write(ActionRequest request, SaleUpdate action) {
            request.set(this.saleId, action.saleId());
            request.setBody(this.changes, action.changes());
        }

        @Override
        protected SaleUpdate read(ActionRequest request) {
            return new SaleUpdate()
                    .withSaleId(request.get(this.saleId))
                    .withChanges(request.body(this.changes));
        }

        @Override
        protected Outcome outcome(ApiReply<SaleDetail> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }

    /**
     * What a change of a sale writes
     *
     * @param status CANCELLED: a draft discarded, or a paid sale refunded
     */
    @Schema(description = "What a change of a sale writes")
    public record SaleChanges(
            @Schema(description = "CANCELLED: a draft discarded, or a paid sale refunded") String status) {

        public static final JsonCodec<SaleChanges> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, SaleChanges value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("status");
                Codecs.STRING.write(out, value.status);
                out.endObject();
            }

            @Override
            public SaleChanges read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                String status = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "status" -> status = Codecs.STRING.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new SaleChanges(status);
            }
        };
    }
}
