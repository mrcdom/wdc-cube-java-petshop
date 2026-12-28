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
import br.com.wdc.petshop.api.sale.SaleStructs.Payment;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleDetail;
import br.com.wdc.petshop.api.user.UserStructs.Profile;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Pays a draft (profiles MANAGER, RECEPTIONIST or CASHIER): the payments add up to its total, the unit's cash register
 * is open today, the stock has every product. The products leave the stock, the store credit goes to the customer's
 * balance, and the sale is paid, at the register, now. Before writing it waits for the demo's issuer, reporting how far
 * it got; a card is declined in the demo when its amount ends in 13 cents: nothing is written.
 */
public final class PaymentAuthorize
        implements ApiAction.Reporting<PaymentAuthorize.Outcome, PaymentAuthorize.Authorizing> {

    /** Who may carry it out. */
    public static final Set<String> ROLES = Profile.roles(SaleStructs.SELLERS);

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final Long saleId;

    private final Payments payments;

    public PaymentAuthorize() {
        this(null, null);
    }

    private PaymentAuthorize(Long saleId, Payments payments) {
        this.saleId = saleId;
        this.payments = payments;
    }

    /** The sale. */
    public PaymentAuthorize withSaleId(Long saleId) {
        return new PaymentAuthorize(saleId, payments);
    }

    public Long saleId() {
        return saleId;
    }

    /** The payments. */
    public PaymentAuthorize withPayments(Payments payments) {
        return new PaymentAuthorize(saleId, payments);
    }

    public Payments payments() {
        return payments;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param sale the sale paid
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(SaleDetail sale, ApiTiming timing) {
    }

    /**
     * What a payment writes
     *
     * @param payments the payments: their sum is the total
     */
    @Schema(description = "What a payment writes")
    public record Payments(
            @Schema(description = "The payments: their sum is the total") List<Payment> payments) {

        public static final JsonCodec<Payments> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, Payments value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("payments");
                Codecs.listOf(Payment.CODEC).write(out, value.payments);
                out.endObject();
            }

            @Override
            public Payments read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                List<Payment> payments = List.of();
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "payments" -> payments = Codecs.listOf(Payment.CODEC).read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new Payments(payments);
            }
        };
    }

    /**
     * How far the issuer's authorization got: what the payment reports while it waits
     *
     * @param percent from 0 to 100
     */
    @Schema(description = "How far the issuer's authorization got: what the payment reports while it waits")
    public record Authorizing(
            @Schema(description = "From 0 to 100") Integer percent) {

        public static final JsonCodec<Authorizing> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, Authorizing value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("percent");
                Codecs.INT.write(out, value.percent);
                out.endObject();
            }

            @Override
            public Authorizing read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                Integer percent = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "percent" -> percent = Codecs.INT.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new Authorizing(percent);
            }
        };
    }

    /** {@code POST /sales/{saleId}/payments}. */
    public static final class Contract extends ActionContract<PaymentAuthorize, SaleDetail, Outcome> {

        private final ActionParam<Long> saleId = path("saleId", ParamType.LONG, "The sale");
        private final ActionBody<Payments> payments = body(Payments.CODEC, Payments.class, "The payments");

        private Contract() {
            super(HttpMethod.POST, "/sales/{saleId}/payments", "sale",
                    "Pays a draft (profiles MANAGER, RECEPTIONIST or CASHIER)",
                    ActionAnswer.of(SaleDetail.CODEC, SaleDetail.class),
                    Api.Error.FORBIDDEN,
                    SaleStructs.Error.SALE_NOT_FOUND,
                    SaleStructs.Error.ALREADY_CLOSED,
                    SaleStructs.Error.NO_ITEMS,
                    SaleStructs.Error.INSTALLMENTS_CREDIT,
                    SaleStructs.Error.PAYMENT_REQUIRED,
                    SaleStructs.Error.PAYMENT_SUM,
                    SaleStructs.Error.CREDIT_NEEDS_CUSTOMER,
                    SaleStructs.Error.REGISTER_CLOSED,
                    SaleStructs.Error.STOCK_SHORT,
                    SaleStructs.Error.CARD_DECLINED);
            reports(Authorizing.CODEC, Authorizing.class, "How far the issuer's authorization got");
        }

        @Override
        protected void write(ActionRequest request, PaymentAuthorize action) {
            request.set(this.saleId, action.saleId());
            request.setBody(this.payments, action.payments());
        }

        @Override
        protected PaymentAuthorize read(ActionRequest request) {
            return new PaymentAuthorize()
                    .withSaleId(request.get(this.saleId))
                    .withPayments(request.body(this.payments));
        }

        @Override
        protected Outcome outcome(ApiReply<SaleDetail> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
