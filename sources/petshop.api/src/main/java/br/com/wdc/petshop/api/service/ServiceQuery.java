package br.com.wdc.petshop.api.service;

import java.util.List;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionParam;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.petshop.api.service.ServiceStructs.ServiceCategory;
import br.com.wdc.petshop.api.service.ServiceStructs.ServiceRow;

/**
 * The services of the catalog, in the order they were registered, with their prices for each size; of a category, when
 * asked.
 */
public final class ServiceQuery implements ApiAction<ServiceQuery.Outcome> {

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final ServiceCategory category;

    public ServiceQuery() {
        this(null);
    }

    private ServiceQuery(ServiceCategory category) {
        this.category = category;
    }

    /** Only the category's. */
    public ServiceQuery withCategory(ServiceCategory category) {
        return new ServiceQuery(category);
    }

    public ServiceCategory category() {
        return category;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param services the services
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(List<ServiceRow> services, ApiTiming timing) {
    }

    /** {@code GET /services}. */
    public static final class Contract extends ActionContract<ServiceQuery, List<ServiceRow>, Outcome> {

        private final ActionParam<ServiceCategory> category = query("category", ServiceCategory.PARAM, "Only the category's");

        private Contract() {
            super(HttpMethod.GET, "/services", "service",
                    "The services",
                    ActionAnswer.listOf(ServiceRow.CODEC, ServiceRow.class));
        }

        @Override
        protected void write(ActionRequest request, ServiceQuery action) {
            request.set(this.category, action.category());
        }

        @Override
        protected ServiceQuery read(ActionRequest request) {
            return new ServiceQuery()
                    .withCategory(request.get(this.category));
        }

        @Override
        protected Outcome outcome(ApiReply<List<ServiceRow>> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
