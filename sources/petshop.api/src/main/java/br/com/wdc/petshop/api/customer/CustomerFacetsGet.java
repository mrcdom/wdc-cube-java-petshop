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
import br.com.wdc.petshop.api.customer.CustomerStructs.CustomerSituation;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * The counts of the customer list's panel under the list's filters: the total, each situation's today and each unit's,
 * every facet counted without its own filter.
 */
public final class CustomerFacetsGet implements ApiAction<CustomerFacetsGet.Outcome> {

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final String search;

    private final CustomerSituation situation;

    private final Long unitId;

    public CustomerFacetsGet() {
        this(null, null, null);
    }

    private CustomerFacetsGet(String search, CustomerSituation situation, Long unitId) {
        this.search = search;
        this.situation = situation;
        this.unitId = unitId;
    }

    /** The words to find, as the list's. */
    public CustomerFacetsGet withSearch(String search) {
        return new CustomerFacetsGet(search, situation, unitId);
    }

    public String search() {
        return search;
    }

    /** The list's situation. */
    public CustomerFacetsGet withSituation(CustomerSituation situation) {
        return new CustomerFacetsGet(search, situation, unitId);
    }

    public CustomerSituation situation() {
        return situation;
    }

    /** The list's unit. */
    public CustomerFacetsGet withUnitId(Long unitId) {
        return new CustomerFacetsGet(search, situation, unitId);
    }

    public Long unitId() {
        return unitId;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param facets the counts
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(CustomerFacets facets, ApiTiming timing) {
    }

    /**
     * The counts of the customer list's panel, each facet without its own filter
     *
     * @param total      the customers every filter selects
     * @param situations each situation's, today, in the situations' order
     * @param units      each unit's, every unit, by name
     */
    @Schema(description = "The counts of the customer list's panel, each facet without its own filter")
    @JsonRecord
    public record CustomerFacets(
            @Schema(description = "The customers every filter selects") Integer total,
            @Schema(description = "Each situation's, today, in the situations' order") List<SituationCount> situations,
            @Schema(description = "Each unit's, every unit, by name") List<UnitCount> units) {

        public static final JsonCodec<CustomerFacets> CODEC = CustomerFacetsGetCustomerFacetsCodec.INSTANCE;
    }

    /**
     * How many customers are in a situation
     *
     * @param situation the situation
     * @param count     how many customers
     */
    @Schema(description = "How many customers are in a situation")
    @JsonRecord
    public record SituationCount(
            @Schema(description = "The situation") CustomerSituation situation,
            @Schema(description = "How many customers") Integer count) {

        public static final JsonCodec<SituationCount> CODEC = CustomerFacetsGetSituationCountCodec.INSTANCE;
    }

    /**
     * How many customers a unit has
     *
     * @param id    the unit's key
     * @param name  the unit's name
     * @param count how many customers
     */
    @Schema(description = "How many customers a unit has")
    @JsonRecord
    public record UnitCount(
            @Schema(description = "The unit's key") Long id,
            @Schema(description = "The unit's name") String name,
            @Schema(description = "How many customers") Integer count) {

        public static final JsonCodec<UnitCount> CODEC = CustomerFacetsGetUnitCountCodec.INSTANCE;
    }

    /** {@code GET /customers/facets}. */
    public static final class Contract extends ActionContract<CustomerFacetsGet, CustomerFacets, Outcome> {

        private final ActionParam<String> search = query("q", ParamType.STRING, "The words to find, as the list's");
        private final ActionParam<CustomerSituation> situation = query("situation", CustomerSituation.PARAM,
                "The list's situation");
        private final ActionParam<Long> unitId = query("unit", ParamType.LONG, "The list's unit").atLeast(1);

        private Contract() {
            super(HttpMethod.GET, "/customers/facets", "customer",
                    "The counts of the customer list's panel",
                    ActionAnswer.of(CustomerFacets.CODEC, CustomerFacets.class));
        }

        @Override
        protected void write(ActionRequest request, CustomerFacetsGet action) {
            request.set(this.search, action.search());
            request.set(this.situation, action.situation());
            request.set(this.unitId, action.unitId());
        }

        @Override
        protected CustomerFacetsGet read(ActionRequest request) {
            return new CustomerFacetsGet()
                    .withSearch(request.get(this.search))
                    .withSituation(request.get(this.situation))
                    .withUnitId(request.get(this.unitId));
        }

        @Override
        protected Outcome outcome(ApiReply<CustomerFacets> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
