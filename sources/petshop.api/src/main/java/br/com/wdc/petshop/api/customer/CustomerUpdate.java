package br.com.wdc.petshop.api.customer;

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
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.framework.api.ParamType;
import br.com.wdc.petshop.api.customer.CustomerStructs.CustomerFields;
import br.com.wdc.petshop.api.customer.CustomerStructs.CustomerRow;
import br.com.wdc.petshop.api.user.UserStructs.Profile;

/**
 * Changes a customer's registration: every field, as a creation writes them (profiles MANAGER, RECEPTIONIST or
 * CASHIER). The unit, when null, stays as it is.
 */
public final class CustomerUpdate implements ApiAction<CustomerUpdate.Outcome> {

    /** Who may carry it out. */
    public static final Set<String> ROLES = Profile.roles(CustomerStructs.WRITERS);

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final Long customerId;

    private final CustomerFields fields;

    public CustomerUpdate() {
        this(null, null);
    }

    private CustomerUpdate(Long customerId, CustomerFields fields) {
        this.customerId = customerId;
        this.fields = fields;
    }

    /** The customer. */
    public CustomerUpdate withCustomerId(Long customerId) {
        return new CustomerUpdate(customerId, fields);
    }

    public Long customerId() {
        return customerId;
    }

    /** What the registration writes. */
    public CustomerUpdate withFields(CustomerFields fields) {
        return new CustomerUpdate(customerId, fields);
    }

    public CustomerFields fields() {
        return fields;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param customer the customer as they now stand
     * @param timing   how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(CustomerRow customer, ApiTiming timing) {
    }

    /** {@code PUT /customers/{customerId}}. */
    public static final class Contract extends ActionContract<CustomerUpdate, CustomerRow, Outcome> {

        private final ActionParam<Long> customerId = path("customerId", ParamType.LONG, "The customer");
        private final ActionBody<CustomerFields> fields = body(CustomerFields.CODEC, CustomerFields.class,
                "What the registration writes");

        private Contract() {
            super(HttpMethod.PUT, "/customers/{customerId}", "customer",
                    "Changes a customer (profiles MANAGER, RECEPTIONIST or CASHIER)",
                    ActionAnswer.of(CustomerRow.CODEC, CustomerRow.class),
                    Api.Error.FORBIDDEN,
                    CustomerStructs.Error.CUSTOMER_NOT_FOUND,
                    CustomerStructs.Error.INVALID_NAME,
                    CustomerStructs.Error.INVALID_CPF,
                    CustomerStructs.Error.CPF_TAKEN,
                    CustomerStructs.Error.PHONE_REQUIRED,
                    CustomerStructs.Error.INVALID_PHONE,
                    CustomerStructs.Error.INVALID_EMAIL,
                    CustomerStructs.Error.INVALID_CEP,
                    CustomerStructs.Error.REFERRER_MISSING,
                    CustomerStructs.Error.UNIT_MISSING);
        }

        @Override
        protected void write(ActionRequest request, CustomerUpdate action) {
            request.set(this.customerId, action.customerId());
            request.setBody(this.fields, action.fields());
        }

        @Override
        protected CustomerUpdate read(ActionRequest request) {
            return new CustomerUpdate()
                    .withCustomerId(request.get(this.customerId))
                    .withFields(request.body(this.fields));
        }

        @Override
        protected Outcome outcome(ApiReply<CustomerRow> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
