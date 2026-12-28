package br.com.wdc.petshop.api.customer;

import java.util.Set;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionBody;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.Api;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.petshop.api.customer.CustomerStructs.CustomerFields;
import br.com.wdc.petshop.api.customer.CustomerStructs.CustomerRow;
import br.com.wdc.petshop.api.user.UserStructs.Profile;

/**
 * Registers a customer, with a zero balance: a valid CPF no one else has, at least one phone (profiles MANAGER,
 * RECEPTIONIST or CASHIER).
 */
public final class CustomerCreate implements ApiAction<CustomerCreate.Outcome> {

    /** Who may carry it out. */
    public static final Set<String> ROLES = Profile.roles(CustomerStructs.WRITERS);

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final CustomerFields fields;

    public CustomerCreate() {
        this(null);
    }

    private CustomerCreate(CustomerFields fields) {
        this.fields = fields;
    }

    /** What the registration writes. */
    public CustomerCreate withFields(CustomerFields fields) {
        return new CustomerCreate(fields);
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
     * @param customer the customer registered
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(CustomerRow customer, ApiTiming timing) {
    }

    /** {@code POST /customers}. */
    public static final class Contract extends ActionContract<CustomerCreate, CustomerRow, Outcome> {

        private final ActionBody<CustomerFields> fields = body(CustomerFields.CODEC, CustomerFields.class,
                "What the registration writes");

        private Contract() {
            super(HttpMethod.POST, "/customers", "customer",
                    "Registers a customer (profiles MANAGER, RECEPTIONIST or CASHIER)",
                    ActionAnswer.of(CustomerRow.CODEC, CustomerRow.class),
                    Api.Error.FORBIDDEN,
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
        protected void write(ActionRequest request, CustomerCreate action) {
            request.setBody(this.fields, action.fields());
        }

        @Override
        protected CustomerCreate read(ActionRequest request) {
            return new CustomerCreate()
                    .withFields(request.body(this.fields));
        }

        @Override
        protected Outcome outcome(ApiReply<CustomerRow> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
