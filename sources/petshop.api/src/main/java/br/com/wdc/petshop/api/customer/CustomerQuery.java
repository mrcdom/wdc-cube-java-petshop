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
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * A page of customers, by name: those every word of the search finds in their name, CPF, e-mail or phones, of a unit
 * or of every one. The list's other filters and orders come with the customers' screen (pet shop D30).
 */
public final class CustomerQuery implements ApiAction<CustomerQuery.Outcome> {

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    /** How many customers a page has when the request does not say. */
    public static final int DEFAULT_SIZE = 25;

    /** The most customers a page has. */
    public static final int MAX_SIZE = 100;

    /**
     * What it answers.
     *
     * @param page   the page of customers
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(CustomerPage page, ApiTiming timing) {
    }

    private final String search;

    private final Long unitId;

    private final Integer page;

    private final Integer size;

    public CustomerQuery() {
        this(null, null, null, null);
    }

    private CustomerQuery(String search, Long unitId, Integer page, Integer size) {
        this.search = search;
        this.unitId = unitId;
        this.page = page;
        this.size = size;
    }

    /** The words to find, each in the name, the CPF, the e-mail or a phone, accents and case aside. */
    public CustomerQuery withSearch(String search) {
        return new CustomerQuery(search, unitId, page, size);
    }

    /** Only those registered at the unit. */
    public CustomerQuery withUnitId(Long unitId) {
        return new CustomerQuery(search, unitId, page, size);
    }

    /** The page, from 0; past the last, the last. */
    public CustomerQuery withPage(Integer page) {
        return new CustomerQuery(search, unitId, page, size);
    }

    /** How many customers a page has. */
    public CustomerQuery withSize(Integer size) {
        return new CustomerQuery(search, unitId, page, size);
    }

    public String search() {
        return search;
    }

    public Long unitId() {
        return unitId;
    }

    public Integer page() {
        return page;
    }

    public Integer size() {
        return size;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /** {@code GET /customers?q=&unit=&page=&size=}. */
    public static final class Contract extends ActionContract<CustomerQuery, CustomerPage, Outcome> {

        private final ActionParam<String> search = query("q", ParamType.STRING,
                "The words to find, each in the name, the CPF, the e-mail or a phone, accents and case aside");
        private final ActionParam<Long> unitId = query("unit", ParamType.LONG, "Only those registered at the unit")
                .atLeast(1);
        private final ActionParam<Integer> page = query("page", ParamType.INT,
                "The page, from 0; past the last, the last; 0 when absent").atLeast(0);
        private final ActionParam<Integer> size = query("size", ParamType.INT,
                "How many customers a page has, 1 to " + MAX_SIZE + "; " + DEFAULT_SIZE + " when absent")
                .atLeast(1)
                .atMost(MAX_SIZE);

        private Contract() {
            super(HttpMethod.GET, "/customers", "customer", "A page of customers, by name",
                    ActionAnswer.of(CustomerPage.CODEC, CustomerPage.class));
        }

        @Override
        protected void write(ActionRequest request, CustomerQuery action) {
            request.set(search, action.search());
            request.set(unitId, action.unitId());
            request.set(page, action.page());
            request.set(size, action.size());
        }

        @Override
        protected CustomerQuery read(ActionRequest request) {
            return new CustomerQuery().withSearch(request.get(search))
                    .withUnitId(request.get(unitId))
                    .withPage(request.get(page))
                    .withSize(request.get(size));
        }

        @Override
        protected Outcome outcome(ApiReply<CustomerPage> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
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

    /**
     * A customer as a list shows them
     *
     * @param id the customer's key
     * @param name the name
     * @param cpf the CPF, digits only
     * @param phones the phones, digits only, the first the main one
     * @param unitId the unit they are registered at
     */
    @Schema(description = "A customer as a list shows them")
    public record CustomerRow(
            @Schema(description = "The customer's key") Long id,
            @Schema(description = "The name") String name,
            @Schema(description = "The CPF, digits only") String cpf,
            @Schema(description = "The phones, digits only, the first the main one") List<String> phones,
            @Schema(description = "The unit they are registered at") Long unitId) {

        public static final JsonCodec<CustomerRow> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, CustomerRow value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("id");
                Codecs.LONG.write(out, value.id);
                out.name("name");
                Codecs.STRING.write(out, value.name);
                out.name("cpf");
                Codecs.STRING.write(out, value.cpf);
                out.name("phones");
                Codecs.listOf(Codecs.STRING).write(out, value.phones);
                out.name("unitId");
                Codecs.LONG.write(out, value.unitId);
                out.endObject();
            }

            @Override
            public CustomerRow read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                Long id = null;
                String name = null;
                String cpf = null;
                List<String> phones = List.of();
                Long unitId = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "id" -> id = Codecs.LONG.read(in);
                    case "name" -> name = Codecs.STRING.read(in);
                    case "cpf" -> cpf = Codecs.STRING.read(in);
                    case "phones" -> phones = Codecs.listOf(Codecs.STRING).read(in);
                    case "unitId" -> unitId = Codecs.LONG.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new CustomerRow(id, name, cpf, phones, unitId);
            }
        };
    }
}
