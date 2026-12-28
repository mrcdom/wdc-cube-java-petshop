package br.com.wdc.petshop.api.customer;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionParam;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.framework.api.ParamType;
import br.com.wdc.petshop.api.customer.CustomerStructs.CustomerRow;

/** A customer, with their unit's name, their pet count and their situation today. */
public final class CustomerGet implements ApiAction<CustomerGet.Outcome> {

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final Long customerId;

    public CustomerGet() {
        this(null);
    }

    private CustomerGet(Long customerId) {
        this.customerId = customerId;
    }

    /** The customer. */
    public CustomerGet withCustomerId(Long customerId) {
        return new CustomerGet(customerId);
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
     * @param customer the customer
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(CustomerRow customer, ApiTiming timing) {
    }

    /** {@code GET /customers/{customerId}}. */
    public static final class Contract extends ActionContract<CustomerGet, CustomerRow, Outcome> {

        private final ActionParam<Long> customerId = path("customerId", ParamType.LONG, "The customer");

        private Contract() {
            super(HttpMethod.GET, "/customers/{customerId}", "customer",
                    "A customer",
                    ActionAnswer.of(CustomerRow.CODEC, CustomerRow.class),
                    CustomerStructs.Error.CUSTOMER_NOT_FOUND);
        }

        @Override
        protected void write(ActionRequest request, CustomerGet action) {
            request.set(this.customerId, action.customerId());
        }

        @Override
        protected CustomerGet read(ActionRequest request) {
            return new CustomerGet()
                    .withCustomerId(request.get(this.customerId));
        }

        @Override
        protected Outcome outcome(ApiReply<CustomerRow> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
