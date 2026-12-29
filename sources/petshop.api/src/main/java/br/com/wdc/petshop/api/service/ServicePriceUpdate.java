package br.com.wdc.petshop.api.service;

import java.util.List;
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
import br.com.wdc.framework.api.JsonCodec;
import br.com.wdc.framework.api.JsonRecord;
import br.com.wdc.petshop.api.service.ServiceStructs.ServicePrices;
import br.com.wdc.petshop.api.service.ServiceStructs.ServiceRow;
import br.com.wdc.petshop.api.user.UserStructs.Profile;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Saves the services' table (profile MANAGER): each service's prices for the four sizes and, when given, its minutes,
 * at once.
 */
public final class ServicePriceUpdate implements ApiAction<ServicePriceUpdate.Outcome> {

    /** Who may carry it out. */
    public static final Set<String> ROLES = Profile.roles(ServiceStructs.WRITERS);

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final PriceTable table;

    public ServicePriceUpdate() {
        this(null);
    }

    private ServicePriceUpdate(PriceTable table) {
        this.table = table;
    }

    /** The prices. */
    public ServicePriceUpdate withTable(PriceTable table) {
        return new ServicePriceUpdate(table);
    }

    public PriceTable table() {
        return table;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param services the services changed, as they now stand
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(List<ServiceRow> services, ApiTiming timing) {
    }

    /**
     * The prices a price table saves
     *
     * @param services each service's prices
     */
    @Schema(description = "The prices a price table saves")
    @JsonRecord
    public record PriceTable(
            @Schema(description = "Each service's prices") List<ServicePrices> services) {

        public static final JsonCodec<PriceTable> CODEC = ServicePriceUpdatePriceTableCodec.INSTANCE;
    }

    /** {@code PATCH /services/prices}. */
    public static final class Contract extends ActionContract<ServicePriceUpdate, List<ServiceRow>, Outcome> {

        private final ActionBody<PriceTable> table = body(PriceTable.CODEC, PriceTable.class, "The prices");

        private Contract() {
            super(HttpMethod.PATCH, "/services/prices", "service",
                    "Saves the price table (profile MANAGER)",
                    ActionAnswer.listOf(ServiceRow.CODEC, ServiceRow.class),
                    Api.Error.FORBIDDEN,
                    ServiceStructs.Error.SERVICE_NOT_FOUND,
                    ServiceStructs.Error.INVALID_PRICES,
                    ServiceStructs.Error.INVALID_MINUTES);
        }

        @Override
        protected void write(ActionRequest request, ServicePriceUpdate action) {
            request.setBody(this.table, action.table());
        }

        @Override
        protected ServicePriceUpdate read(ActionRequest request) {
            return new ServicePriceUpdate()
                    .withTable(request.body(this.table));
        }

        @Override
        protected Outcome outcome(ApiReply<List<ServiceRow>> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
