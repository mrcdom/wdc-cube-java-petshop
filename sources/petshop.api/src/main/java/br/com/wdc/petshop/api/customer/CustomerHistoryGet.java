package br.com.wdc.petshop.api.customer;

import java.util.List;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionParam;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.framework.api.JsonCodec;
import br.com.wdc.framework.api.JsonRecord;
import br.com.wdc.framework.api.ParamType;
import br.com.wdc.petshop.api.sale.SaleStructs.PaymentMethod;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleStatus;
import br.com.wdc.petshop.api.visit.VisitStructs.VisitStatus;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * The customer's history: up to 100 visits of their pets and 100 purchases, the most recent first (pet shop D32: the
 * tab's own records).
 */
public final class CustomerHistoryGet implements ApiAction<CustomerHistoryGet.Outcome> {

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final Long customerId;

    public CustomerHistoryGet() {
        this(null);
    }

    private CustomerHistoryGet(Long customerId) {
        this.customerId = customerId;
    }

    /** The customer. */
    public CustomerHistoryGet withCustomerId(Long customerId) {
        return new CustomerHistoryGet(customerId);
    }

    public Long customerId() {
        return customerId;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param history the visits and purchases
     * @param timing  how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(CustomerHistory history, ApiTiming timing) {
    }

    /**
     * The customer's visits and purchases, the most recent first
     *
     * @param visits up to 100 visits of their pets
     * @param sales  up to 100 purchases
     */
    @Schema(description = "The customer's visits and purchases, the most recent first")
    @JsonRecord
    public record CustomerHistory(
            @Schema(description = "Up to 100 visits of their pets") List<HistoryVisit> visits,
            @Schema(description = "Up to 100 purchases") List<HistorySale> sales) {

        public static final JsonCodec<CustomerHistory> CODEC = CustomerHistoryGetCustomerHistoryCodec.INSTANCE;
    }

    /**
     * A visit of one of the customer's pets
     *
     * @param id               the visit's key
     * @param start            when it starts, YYYY-MM-DDTHH:MM
     * @param petName          the pet's name
     * @param serviceNames     its services' names, in the request's language
     * @param professionalName who serves it
     * @param status           where it is
     * @param price            its services' prices for the pet's size, in cents
     */
    @Schema(description = "A visit of one of the customer's pets")
    @JsonRecord
    public record HistoryVisit(
            @Schema(description = "The visit's key") Long id,
            @Schema(description = "When it starts, YYYY-MM-DDTHH:MM") String start,
            @Schema(description = "The pet's name") String petName,
            @Schema(description = "Its services' names, in the request's language") List<String> serviceNames,
            @Schema(description = "Who serves it") String professionalName,
            @Schema(description = "Where it is") VisitStatus status,
            @Schema(description = "Its services' prices for the pet's size, in cents") Integer price) {

        public static final JsonCodec<HistoryVisit> CODEC = CustomerHistoryGetHistoryVisitCodec.INSTANCE;
    }

    /**
     * A purchase of the customer
     *
     * @param id        the sale's key
     * @param at        when it was made, YYYY-MM-DDTHH:MM
     * @param status    where it is
     * @param total     the total, in cents
     * @param itemCount the sum of the items' quantities
     * @param methods   the payment methods used, each once
     */
    @Schema(description = "A purchase of the customer")
    @JsonRecord
    public record HistorySale(
            @Schema(description = "The sale's key") Long id,
            @Schema(description = "When it was made, YYYY-MM-DDTHH:MM") String at,
            @Schema(description = "Where it is") SaleStatus status,
            @Schema(description = "The total, in cents") Integer total,
            @Schema(description = "The sum of the items' quantities") Integer itemCount,
            @Schema(description = "The payment methods used, each once") List<PaymentMethod> methods) {

        public static final JsonCodec<HistorySale> CODEC = CustomerHistoryGetHistorySaleCodec.INSTANCE;
    }

    /** {@code GET /customers/{customerId}/history}. */
    public static final class Contract extends ActionContract<CustomerHistoryGet, CustomerHistory, Outcome> {

        private final ActionParam<Long> customerId = path("customerId", ParamType.LONG, "The customer");

        private Contract() {
            super(HttpMethod.GET, "/customers/{customerId}/history", "customer",
                    "A customer's visits and purchases",
                    ActionAnswer.of(CustomerHistory.CODEC, CustomerHistory.class),
                    CustomerStructs.Error.CUSTOMER_NOT_FOUND);
        }

        @Override
        protected void write(ActionRequest request, CustomerHistoryGet action) {
            request.set(this.customerId, action.customerId());
        }

        @Override
        protected CustomerHistoryGet read(ActionRequest request) {
            return new CustomerHistoryGet().withCustomerId(request.get(this.customerId));
        }

        @Override
        protected Outcome outcome(ApiReply<CustomerHistory> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
