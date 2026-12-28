package br.com.wdc.petshop.api.customer;

import java.util.List;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionParam;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.Codecs;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.framework.api.JsonCodec;
import br.com.wdc.framework.api.ParamType;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectInput;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectOutput;
import br.com.wdc.petshop.api.customer.CustomerStructs.CustomerRow;
import br.com.wdc.petshop.api.customer.CustomerStructs.CustomerSituation;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * A page of customers: those every word of the search finds in their name, CPF, e-mail or phones, of a situation
 * today and of a unit, in the order asked (by name when none is).
 */
public final class CustomerQuery implements ApiAction<CustomerQuery.Outcome> {

    /** How many customers a page has when the request does not say. */
    public static final int DEFAULT_SIZE = 25;

    /** The most customers a page has. */
    public static final int MAX_SIZE = 100;

    /** The fields the list sorts by. */
    public static final List<String> SORT_FIELDS = List.of("id", "name", "cpf", "createdAt", "balance", "petCount",
            "unitName", "situation");

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final String search;

    private final CustomerSituation situation;

    private final Long unitId;

    private final List<String> sort;

    private final Integer page;

    private final Integer size;

    public CustomerQuery() {
        this(null, null, null, null, null, null);
    }

    private CustomerQuery(String search, CustomerSituation situation, Long unitId, List<String> sort, Integer page, Integer size) {
        this.search = search;
        this.situation = situation;
        this.unitId = unitId;
        this.sort = sort;
        this.page = page;
        this.size = size;
    }

    /** The words to find, each in the name, the CPF, the e-mail or a phone, accents and case aside. */
    public CustomerQuery withSearch(String search) {
        return new CustomerQuery(search, situation, unitId, sort, page, size);
    }

    public String search() {
        return search;
    }

    /** Only those in the situation today. */
    public CustomerQuery withSituation(CustomerSituation situation) {
        return new CustomerQuery(search, situation, unitId, sort, page, size);
    }

    public CustomerSituation situation() {
        return situation;
    }

    /** Only those registered at the unit. */
    public CustomerQuery withUnitId(Long unitId) {
        return new CustomerQuery(search, situation, unitId, sort, page, size);
    }

    public Long unitId() {
        return unitId;
    }

    /** The order, each term field:asc or field:desc, the fields of SORT_FIELDS; by name when none. */
    public CustomerQuery withSort(List<String> sort) {
        return new CustomerQuery(search, situation, unitId, sort, page, size);
    }

    public List<String> sort() {
        return sort;
    }

    /** The page, from 0; past the last, the last; 0 when absent. */
    public CustomerQuery withPage(Integer page) {
        return new CustomerQuery(search, situation, unitId, sort, page, size);
    }

    public Integer page() {
        return page;
    }

    /** How many customers a page has, 1 to 100; 25 when absent. */
    public CustomerQuery withSize(Integer size) {
        return new CustomerQuery(search, situation, unitId, sort, page, size);
    }

    public Integer size() {
        return size;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param page the page of customers
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(CustomerPage page, ApiTiming timing) {
    }

    /**
     * A page of customers
     *
     * @param items the customers of the page
     * @param page the page, from 0
     * @param totalPages how many pages there are
     * @param totalItems how many customers there are
     */
    @Schema(description = "A page of customers")
    public record CustomerPage(
            @Schema(description = "The customers of the page") List<CustomerRow> items,
            @Schema(description = "The page, from 0") Integer page,
            @Schema(description = "How many pages there are") Integer totalPages,
            @Schema(description = "How many customers there are") Integer totalItems) {

        public static final JsonCodec<CustomerPage> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, CustomerPage value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("items");
                Codecs.listOf(CustomerRow.CODEC).write(out, value.items);
                out.name("page");
                Codecs.INT.write(out, value.page);
                out.name("totalPages");
                Codecs.INT.write(out, value.totalPages);
                out.name("totalItems");
                Codecs.INT.write(out, value.totalItems);
                out.endObject();
            }

            @Override
            public CustomerPage read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                List<CustomerRow> items = List.of();
                Integer page = null;
                Integer totalPages = null;
                Integer totalItems = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "items" -> items = Codecs.listOf(CustomerRow.CODEC).read(in);
                    case "page" -> page = Codecs.INT.read(in);
                    case "totalPages" -> totalPages = Codecs.INT.read(in);
                    case "totalItems" -> totalItems = Codecs.INT.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new CustomerPage(items, page, totalPages, totalItems);
            }
        };
    }

    /** {@code GET /customers}. */
    public static final class Contract extends ActionContract<CustomerQuery, CustomerPage, Outcome> {

        private final ActionParam<String> search = query("q", ParamType.STRING,
                "The words to find, each in the name, the CPF, the e-mail or a phone, accents and case aside");
        private final ActionParam<CustomerSituation> situation = query("situation", CustomerSituation.PARAM,
                "Only those in the situation today");
        private final ActionParam<Long> unitId = query("unit", ParamType.LONG,
                "Only those registered at the unit").atLeast(1);
        private final ActionParam<List<String>> sort = queryList("sort", ParamType.STRING,
                "The order, each term field:asc or field:desc, the fields of SORT_FIELDS; by name when none");
        private final ActionParam<Integer> page = query("page", ParamType.INT,
                "The page, from 0; past the last, the last; 0 when absent").atLeast(0);
        private final ActionParam<Integer> size = query("size", ParamType.INT,
                "How many customers a page has, 1 to 100; 25 when absent")
                .atLeast(1)
                .atMost(MAX_SIZE);

        private Contract() {
            super(HttpMethod.GET, "/customers", "customer",
                    "A page of customers, with the search, the situation and the unit",
                    ActionAnswer.of(CustomerPage.CODEC, CustomerPage.class));
        }

        @Override
        protected void write(ActionRequest request, CustomerQuery action) {
            request.set(this.search, action.search());
            request.set(this.situation, action.situation());
            request.set(this.unitId, action.unitId());
            request.set(this.sort, action.sort());
            request.set(this.page, action.page());
            request.set(this.size, action.size());
        }

        @Override
        protected CustomerQuery read(ActionRequest request) {
            return new CustomerQuery()
                    .withSearch(request.get(this.search))
                    .withSituation(request.get(this.situation))
                    .withUnitId(request.get(this.unitId))
                    .withSort(request.get(this.sort))
                    .withPage(request.get(this.page))
                    .withSize(request.get(this.size));
        }

        @Override
        protected Outcome outcome(ApiReply<CustomerPage> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
