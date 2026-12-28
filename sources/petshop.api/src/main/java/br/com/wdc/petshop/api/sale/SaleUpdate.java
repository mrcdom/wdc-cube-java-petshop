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
import br.com.wdc.petshop.api.sale.SaleStructs.SaleItemInput;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleStatus;
import br.com.wdc.petshop.api.user.UserStructs.Profile;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Changes a sale (profiles MANAGER, RECEPTIONIST or CASHIER): a draft's items and customer, or cancels it; a paid
 * sale, refunded by a manager alone, gives its products back to the stock and its store credit back to the customer.
 */
public final class SaleUpdate implements ApiAction<SaleUpdate.Outcome> {

    /** Who may carry it out. */
    public static final Set<String> ROLES = Profile.roles(SaleStructs.CANCELLERS);

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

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

    public Long saleId() {
        return saleId;
    }

    /** The changes. */
    public SaleUpdate withChanges(SaleChanges changes) {
        return new SaleUpdate(saleId, changes);
    }

    public SaleChanges changes() {
        return changes;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param sale the sale as it now stands
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(SaleDetail sale, ApiTiming timing) {
    }

    /**
     * What a change of a sale writes; a field left null stays as it is
     *
     * @param status cANCELLED: a draft discarded, or a paid sale refunded; null: no cancellation
     * @param items A draft's items, the whole list; null: the same
     * @param customer A draft's customer; null: the same
     */
    @Schema(description = "What a change of a sale writes; a field left null stays as it is")
    public record SaleChanges(
            @Schema(description = "CANCELLED: a draft discarded, or a paid sale refunded; null: no cancellation")
                    SaleStatus status,
            @Schema(description = "A draft's items, the whole list; null: the same") List<SaleItemInput> items,
            @Schema(description = "A draft's customer; null: the same") CustomerChoice customer) {

        public static final JsonCodec<SaleChanges> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, SaleChanges value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("status");
                SaleStatus.CODEC.write(out, value.status);
                out.name("items");
                Codecs.listOf(SaleItemInput.CODEC).write(out, value.items);
                out.name("customer");
                CustomerChoice.CODEC.write(out, value.customer);
                out.endObject();
            }

            @Override
            public SaleChanges read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                SaleStatus status = null;
                List<SaleItemInput> items = List.of();
                CustomerChoice customer = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "status" -> status = SaleStatus.CODEC.read(in);
                    case "items" -> items = Codecs.listOf(SaleItemInput.CODEC).read(in);
                    case "customer" -> customer = CustomerChoice.CODEC.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new SaleChanges(status, items, customer);
            }
        };
    }

    /**
     * The customer a draft is for
     *
     * @param id the customer; null: none
     */
    @Schema(description = "The customer a draft is for")
    public record CustomerChoice(
            @Schema(description = "The customer; null: none") Long id) {

        public static final JsonCodec<CustomerChoice> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, CustomerChoice value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("id");
                Codecs.LONG.write(out, value.id);
                out.endObject();
            }

            @Override
            public CustomerChoice read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                Long id = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "id" -> id = Codecs.LONG.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new CustomerChoice(id);
            }
        };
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
                    SaleStructs.Error.CANCEL_MANAGER_ONLY,
                    SaleStructs.Error.DRAFT_ONLY,
                    SaleStructs.Error.CUSTOMER_MISSING,
                    SaleStructs.Error.PRODUCT_MISSING,
                    SaleStructs.Error.SERVICE_MISSING,
                    SaleStructs.Error.DISCOUNT_TOO_HIGH);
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
}
