package br.com.wdc.petshop.api.supplier;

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
import br.com.wdc.petshop.api.supplier.SupplierStructs.SupplierRow;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * A page of suppliers: those every word of the search finds in their name, CNPJ or contacts, in the order asked (by
 * name when none is).
 */
public final class SupplierQuery implements ApiAction<SupplierQuery.Outcome> {

    /** How many rows a page has when the request does not say. */
    public static final int DEFAULT_SIZE = 25;

    /** The most rows a page has. */
    public static final int MAX_SIZE = 100;

    /** The fields the list sorts by. */
    public static final List<String> SORT_FIELDS = List.of("id", "name", "cnpj", "leadDays", "productCount",
            "openOrders");

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final String search;

    private final List<String> sort;

    private final Integer page;

    private final Integer size;

    public SupplierQuery() {
        this(null, null, null, null);
    }

    private SupplierQuery(String search, List<String> sort, Integer page, Integer size) {
        this.search = search;
        this.sort = sort;
        this.page = page;
        this.size = size;
    }

    /** The words to find, each in the name, the CNPJ or a contact, accents aside. */
    public SupplierQuery withSearch(String search) {
        return new SupplierQuery(search, sort, page, size);
    }

    public String search() {
        return search;
    }

    /** The order, each term field:asc or field:desc, the fields of SORT_FIELDS. */
    public SupplierQuery withSort(List<String> sort) {
        return new SupplierQuery(search, sort, page, size);
    }

    public List<String> sort() {
        return sort;
    }

    /** The page, from 0; past the last, the last; 0 when absent. */
    public SupplierQuery withPage(Integer page) {
        return new SupplierQuery(search, sort, page, size);
    }

    public Integer page() {
        return page;
    }

    /** How many rows a page has, 1 to 100; 25 when absent. */
    public SupplierQuery withSize(Integer size) {
        return new SupplierQuery(search, sort, page, size);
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
     * @param page the page of suppliers
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(SupplierPage page, ApiTiming timing) {
    }

    /**
     * A page of suppliers
     *
     * @param items the suppliers of the page
     * @param page the page, from 0
     * @param totalPages how many pages there are
     * @param totalItems how many suppliers there are
     */
    @Schema(description = "A page of suppliers")
    public record SupplierPage(
            @Schema(description = "The suppliers of the page") List<SupplierRow> items,
            @Schema(description = "The page, from 0") Integer page,
            @Schema(description = "How many pages there are") Integer totalPages,
            @Schema(description = "How many suppliers there are") Integer totalItems) {

        public static final JsonCodec<SupplierPage> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, SupplierPage value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("items");
                Codecs.listOf(SupplierRow.CODEC).write(out, value.items);
                out.name("page");
                Codecs.INT.write(out, value.page);
                out.name("totalPages");
                Codecs.INT.write(out, value.totalPages);
                out.name("totalItems");
                Codecs.INT.write(out, value.totalItems);
                out.endObject();
            }

            @Override
            public SupplierPage read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                List<SupplierRow> items = List.of();
                Integer page = null;
                Integer totalPages = null;
                Integer totalItems = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "items" -> items = Codecs.listOf(SupplierRow.CODEC).read(in);
                    case "page" -> page = Codecs.INT.read(in);
                    case "totalPages" -> totalPages = Codecs.INT.read(in);
                    case "totalItems" -> totalItems = Codecs.INT.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new SupplierPage(items, page, totalPages, totalItems);
            }
        };
    }

    /** {@code GET /suppliers}. */
    public static final class Contract extends ActionContract<SupplierQuery, SupplierPage, Outcome> {

        private final ActionParam<String> search = query("q", ParamType.STRING,
                "The words to find, each in the name, the CNPJ or a contact, accents aside");
        private final ActionParam<List<String>> sort = queryList("sort", ParamType.STRING,
                "The order, each term field:asc or field:desc, the fields of SORT_FIELDS");
        private final ActionParam<Integer> page = query("page", ParamType.INT,
                "The page, from 0; past the last, the last; 0 when absent").atLeast(0);
        private final ActionParam<Integer> size = query("size", ParamType.INT,
                "How many rows a page has, 1 to 100; 25 when absent")
                .atLeast(1)
                .atMost(MAX_SIZE);

        private Contract() {
            super(HttpMethod.GET, "/suppliers", "supplier",
                    "A page of suppliers, with the search",
                    ActionAnswer.of(SupplierPage.CODEC, SupplierPage.class));
        }

        @Override
        protected void write(ActionRequest request, SupplierQuery action) {
            request.set(this.search, action.search());
            request.set(this.sort, action.sort());
            request.set(this.page, action.page());
            request.set(this.size, action.size());
        }

        @Override
        protected SupplierQuery read(ActionRequest request) {
            return new SupplierQuery()
                    .withSearch(request.get(this.search))
                    .withSort(request.get(this.sort))
                    .withPage(request.get(this.page))
                    .withSize(request.get(this.size));
        }

        @Override
        protected Outcome outcome(ApiReply<SupplierPage> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
