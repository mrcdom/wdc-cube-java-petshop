package br.com.wdc.petshop.api.customer;

import java.util.Set;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionParam;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.Api;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.framework.api.ParamType;
import br.com.wdc.petshop.api.user.UserStructs.Profile;

/**
 * Deletes a customer with no visit or purchase on record; their pets, with their vaccines and medical notes, go
 * along (profiles MANAGER or RECEPTIONIST).
 */
public final class CustomerDelete implements ApiAction<CustomerDelete.Outcome> {

    /** Who may carry it out. */
    public static final Set<String> ROLES = Profile.roles(CustomerStructs.DELETERS);

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final Long customerId;

    public CustomerDelete() {
        this(null);
    }

    private CustomerDelete(Long customerId) {
        this.customerId = customerId;
    }

    /** The customer. */
    public CustomerDelete withCustomerId(Long customerId) {
        return new CustomerDelete(customerId);
    }

    public Long customerId() {
        return customerId;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers: no body.
     *
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(ApiTiming timing) {
    }

    /** {@code DELETE /customers/{customerId}}. */
    public static final class Contract extends ActionContract<CustomerDelete, Void, Outcome> {

        private final ActionParam<Long> customerId = path("customerId", ParamType.LONG, "The customer");

        private Contract() {
            super(HttpMethod.DELETE, "/customers/{customerId}", "customer",
                    "Deletes a customer (profiles MANAGER or RECEPTIONIST)",
                    ActionAnswer.none(),
                    Api.Error.FORBIDDEN,
                    CustomerStructs.Error.CUSTOMER_NOT_FOUND,
                    CustomerStructs.Error.CUSTOMER_IN_USE);
        }

        @Override
        protected void write(ActionRequest request, CustomerDelete action) {
            request.set(this.customerId, action.customerId());
        }

        @Override
        protected CustomerDelete read(ActionRequest request) {
            return new CustomerDelete()
                    .withCustomerId(request.get(this.customerId));
        }

        @Override
        protected Outcome outcome(ApiReply<Void> reply) {
            return new Outcome(reply.timing());
        }
    }
}
