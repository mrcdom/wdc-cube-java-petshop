package br.com.wdc.petshop.api.service;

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
import br.com.wdc.petshop.api.service.ServiceStructs.ServiceFields;
import br.com.wdc.petshop.api.service.ServiceStructs.ServiceRow;
import br.com.wdc.petshop.api.user.UserStructs.Profile;

/** Changes a service's registration (profile MANAGER): every field, as a registration writes them. */
public final class ServiceUpdate implements ApiAction<ServiceUpdate.Outcome> {

    /** Who may carry it out. */
    public static final Set<String> ROLES = Profile.roles(ServiceStructs.WRITERS);

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final Long serviceId;

    private final ServiceFields fields;

    public ServiceUpdate() {
        this(null, null);
    }

    private ServiceUpdate(Long serviceId, ServiceFields fields) {
        this.serviceId = serviceId;
        this.fields = fields;
    }

    /** The service. */
    public ServiceUpdate withServiceId(Long serviceId) {
        return new ServiceUpdate(serviceId, fields);
    }

    public Long serviceId() {
        return serviceId;
    }

    /** What the registration writes. */
    public ServiceUpdate withFields(ServiceFields fields) {
        return new ServiceUpdate(serviceId, fields);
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
     * @param service the service as it now stands
     * @param timing  how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(ServiceRow service, ApiTiming timing) {
    }

    /** {@code PUT /services/{serviceId}}. */
    public static final class Contract extends ActionContract<ServiceUpdate, ServiceRow, Outcome> {

        private final ActionParam<Long> serviceId = path("serviceId", ParamType.LONG, "The service");
        private final ActionBody<ServiceFields> fields = body(ServiceFields.CODEC, ServiceFields.class,
                "What the registration writes");

        private Contract() {
            super(HttpMethod.PUT, "/services/{serviceId}", "service",
                    "Changes a service (profile MANAGER)",
                    ActionAnswer.of(ServiceRow.CODEC, ServiceRow.class),
                    Api.Error.FORBIDDEN,
                    ServiceStructs.Error.SERVICE_NOT_FOUND,
                    ServiceStructs.Error.INVALID_CATEGORY,
                    ServiceStructs.Error.INVALID_NAME,
                    ServiceStructs.Error.INVALID_MINUTES,
                    ServiceStructs.Error.INVALID_PRICES,
                    ServiceStructs.Error.INVALID_COLOR);
        }

        @Override
        protected void write(ActionRequest request, ServiceUpdate action) {
            request.set(this.serviceId, action.serviceId());
            request.setBody(this.fields, action.fields());
        }

        @Override
        protected ServiceUpdate read(ActionRequest request) {
            return new ServiceUpdate()
                    .withServiceId(request.get(this.serviceId))
                    .withFields(request.body(this.fields));
        }

        @Override
        protected Outcome outcome(ApiReply<ServiceRow> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
