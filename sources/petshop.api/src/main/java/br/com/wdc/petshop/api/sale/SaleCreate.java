package br.com.wdc.petshop.api.sale;

import java.util.Set;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionBody;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.Api;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.Codecs;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.framework.api.JsonCodec;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectInput;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectOutput;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleDetail;
import br.com.wdc.petshop.api.user.UserStructs.Profile;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Opens a draft (the point of sale's cart) at one of the user's units (profiles MANAGER, RECEPTIONIST or
 * CASHIER), sold by the user, with no items.
 */
public final class SaleCreate implements ApiAction<SaleCreate.Outcome> {

    /** Who may carry it out. */
    public static final Set<String> ROLES = Profile.roles(SaleStructs.SELLERS);

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final NewSale sale;

    public SaleCreate() {
        this(null);
    }

    private SaleCreate(NewSale sale) {
        this.sale = sale;
    }

    /** The draft. */
    public SaleCreate withSale(NewSale sale) {
        return new SaleCreate(sale);
    }

    public NewSale sale() {
        return sale;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param sale the draft
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(SaleDetail sale, ApiTiming timing) {
    }

    /**
     * What a new draft writes
     *
     * @param unitId the unit it is made at: one of the user's
     * @param customerId its customer; null: none
     */
    @Schema(description = "What a new draft writes")
    public record NewSale(
            @Schema(description = "The unit it is made at: one of the user's") Long unitId,
            @Schema(description = "Its customer; null: none") Long customerId) {

        public static final JsonCodec<NewSale> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, NewSale value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("unitId");
                Codecs.LONG.write(out, value.unitId);
                out.name("customerId");
                Codecs.LONG.write(out, value.customerId);
                out.endObject();
            }

            @Override
            public NewSale read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                Long unitId = null;
                Long customerId = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "unitId" -> unitId = Codecs.LONG.read(in);
                    case "customerId" -> customerId = Codecs.LONG.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new NewSale(unitId, customerId);
            }
        };
    }

    /** {@code POST /sales}. */
    public static final class Contract extends ActionContract<SaleCreate, SaleDetail, Outcome> {

        private final ActionBody<NewSale> sale = body(NewSale.CODEC, NewSale.class, "The draft");

        private Contract() {
            super(HttpMethod.POST, "/sales", "sale",
                    "Opens a draft (profiles MANAGER, RECEPTIONIST or CASHIER)",
                    ActionAnswer.of(SaleDetail.CODEC, SaleDetail.class),
                    Api.Error.FORBIDDEN,
                    SaleStructs.Error.UNIT_NOT_YOURS,
                    SaleStructs.Error.CUSTOMER_MISSING);
        }

        @Override
        protected void write(ActionRequest request, SaleCreate action) {
            request.setBody(this.sale, action.sale());
        }

        @Override
        protected SaleCreate read(ActionRequest request) {
            return new SaleCreate()
                    .withSale(request.body(this.sale));
        }

        @Override
        protected Outcome outcome(ApiReply<SaleDetail> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
