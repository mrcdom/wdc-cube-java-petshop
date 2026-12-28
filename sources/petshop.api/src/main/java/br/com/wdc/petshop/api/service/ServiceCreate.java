package br.com.wdc.petshop.api.service;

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
import br.com.wdc.petshop.api.service.ServiceStructs.ServiceFields;
import br.com.wdc.petshop.api.service.ServiceStructs.ServiceRow;
import br.com.wdc.petshop.api.user.UserStructs.Profile;

/** Registers a service (profile MANAGER); with no color, its category's. */
public final class ServiceCreate implements ApiAction<ServiceCreate.Outcome> {

    /** Who may carry it out. */
    public static final Set<String> ROLES = Profile.roles(ServiceStructs.WRITERS);

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final ServiceFields fields;

    public ServiceCreate() {
        this(null);
    }

    private ServiceCreate(ServiceFields fields) {
        this.fields = fields;
    }

    /** What the registration writes. */
    public ServiceCreate withFields(ServiceFields fields) {
        return new ServiceCreate(fields);
    }

    public ServiceFields fields() {
        return fields;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param service the service registered
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(ServiceRow service, ApiTiming timing) {
    }

    /** {@code POST /services}. */
    public static final class Contract extends ActionContract<ServiceCreate, ServiceRow, Outcome> {

        private final ActionBody<ServiceFields> fields = body(ServiceFields.CODEC, ServiceFields.class,
                "What the registration writes");

        private Contract() {
            super(HttpMethod.POST, "/services", "service",
                    "Registers a service (profile MANAGER)",
                    ActionAnswer.of(ServiceRow.CODEC, ServiceRow.class),
                    Api.Error.FORBIDDEN,
                    ServiceStructs.Error.INVALID_CATEGORY,
                    ServiceStructs.Error.INVALID_NAME,
                    ServiceStructs.Error.INVALID_MINUTES,
                    ServiceStructs.Error.INVALID_PRICES,
                    ServiceStructs.Error.INVALID_COLOR);
        }

        @Override
        protected void write(ActionRequest request, ServiceCreate action) {
            request.setBody(this.fields, action.fields());
        }

        @Override
        protected ServiceCreate read(ActionRequest request) {
            return new ServiceCreate()
                    .withFields(request.body(this.fields));
        }

        @Override
        protected Outcome outcome(ApiReply<ServiceRow> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
