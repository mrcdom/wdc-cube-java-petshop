package br.com.wdc.petshop.api.sale;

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
import br.com.wdc.framework.commons.lang.SortTerm;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectInput;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectOutput;
import br.com.wdc.petshop.api.sale.SaleStructs.PaymentMethod;
import br.com.wdc.petshop.api.sale.SaleStructs.SalePeriod;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleSort;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleStatus;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleSummary;
import io.swagger.v3.oas.annotations.media.Schema;

/** A page of the sales of the user's units, with the paid ones' sum. */
public final class SaleQuery implements ApiAction<SaleQuery.Outcome> {

    /** How many rows a page has when the request does not say. */
    public static final int DEFAULT_SIZE = 25;

    /** The most rows a page has. */
    public static final int MAX_SIZE = 100;

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final Long unitId;

    private final SalePeriod period;

    private final String from;

    private final String to;

    private final Long sellerId;

    private final PaymentMethod method;

    private final SaleStatus status;

    private final Long customerId;

    private final String search;

    private final List<SortTerm<SaleSort>> sort;

    private final Integer page;

    private final Integer size;

    public SaleQuery() {
        this(null, null, null, null, null, null, null, null, null, null, null, null);
    }

    private SaleQuery(Long unitId, SalePeriod period, String from, String to, Long sellerId, PaymentMethod method, SaleStatus status,
            Long customerId, String search, List<SortTerm<SaleSort>> sort, Integer page, Integer size) {
        this.unitId = unitId;
        this.period = period;
        this.from = from;
        this.to = to;
        this.sellerId = sellerId;
        this.method = method;
        this.status = status;
        this.customerId = customerId;
        this.search = search;
        this.sort = sort;
        this.page = page;
        this.size = size;
    }

    /** Only the unit's; every one of the user's when absent. */
    public SaleQuery withUnitId(Long unitId) {
        return new SaleQuery(unitId, period, from, to, sellerId, method, status, customerId, search, sort, page, size);
    }

    public Long unitId() {
        return unitId;
    }

    /** A period ending today. */
    public SaleQuery withPeriod(SalePeriod period) {
        return new SaleQuery(unitId, period, from, to, sellerId, method, status, customerId, search, sort, page, size);
    }

    public SalePeriod period() {
        return period;
    }

    /** The first day, YYYY-MM-DD; prevails over the period. */
    public SaleQuery withFrom(String from) {
        return new SaleQuery(unitId, period, from, to, sellerId, method, status, customerId, search, sort, page, size);
    }

    public String from() {
        return from;
    }

    /** The last day, YYYY-MM-DD. */
    public SaleQuery withTo(String to) {
        return new SaleQuery(unitId, period, from, to, sellerId, method, status, customerId, search, sort, page, size);
    }

    public String to() {
        return to;
    }

    /** Only the seller's. */
    public SaleQuery withSellerId(Long sellerId) {
        return new SaleQuery(unitId, period, from, to, sellerId, method, status, customerId, search, sort, page, size);
    }

    public Long sellerId() {
        return sellerId;
    }

    /** Only those paid with the method. */
    public SaleQuery withMethod(PaymentMethod method) {
        return new SaleQuery(unitId, period, from, to, sellerId, method, status, customerId, search, sort, page, size);
    }

    public PaymentMethod method() {
        return method;
    }

    /** Only those of the status; every one but drafts when absent. */
    public SaleQuery withStatus(SaleStatus status) {
        return new SaleQuery(unitId, period, from, to, sellerId, method, status, customerId, search, sort, page, size);
    }

    public SaleStatus status() {
        return status;
    }

    /** Only the customer's. */
    public SaleQuery withCustomerId(Long customerId) {
        return new SaleQuery(unitId, period, from, to, sellerId, method, status, customerId, search, sort, page, size);
    }

    public Long customerId() {
        return customerId;
    }

    /** The words to find, each in the number, the customer's or the seller's name. */
    public SaleQuery withSearch(String search) {
        return new SaleQuery(unitId, period, from, to, sellerId, method, status, customerId, search, sort, page, size);
    }

    public String search() {
        return search;
    }

    /** The order; the newest first when none. */
    public SaleQuery withSort(List<SortTerm<SaleSort>> sort) {
        return new SaleQuery(unitId, period, from, to, sellerId, method, status, customerId, search, sort, page, size);
    }

    public List<SortTerm<SaleSort>> sort() {
        return sort;
    }

    /** The page, from 0; past the last, the last; 0 when absent. */
    public SaleQuery withPage(Integer page) {
        return new SaleQuery(unitId, period, from, to, sellerId, method, status, customerId, search, sort, page, size);
    }

    public Integer page() {
        return page;
    }

    /** How many rows a page has, 1 to 100; 25 when absent. */
    public SaleQuery withSize(Integer size) {
        return new SaleQuery(unitId, period, from, to, sellerId, method, status, customerId, search, sort, page, size);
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
     * @param page the page of sales
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(SalesPage page, ApiTiming timing) {
    }

    /**
     * A page of sales, with the paid ones' sum
     *
     * @param items the sales of the page
     * @param page the page, from 0
     * @param totalPages how many pages there are
     * @param totalItems how many sales there are
     * @param sum the paid ones' total, every page's, before the search, in cents
     */
    @Schema(description = "A page of sales, with the paid ones' sum")
    public record SalesPage(
            @Schema(description = "The sales of the page") List<SaleSummary> items,
            @Schema(description = "The page, from 0") Integer page,
            @Schema(description = "How many pages there are") Integer totalPages,
            @Schema(description = "How many sales there are") Integer totalItems,
            @Schema(description = "The paid ones' total, every page's, before the search, in cents") Integer sum) {

        public static final JsonCodec<SalesPage> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, SalesPage value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("items");
                Codecs.listOf(SaleSummary.CODEC).write(out, value.items);
                out.name("page");
                Codecs.INT.write(out, value.page);
                out.name("totalPages");
                Codecs.INT.write(out, value.totalPages);
                out.name("totalItems");
                Codecs.INT.write(out, value.totalItems);
                out.name("sum");
                Codecs.INT.write(out, value.sum);
                out.endObject();
            }

            @Override
            public SalesPage read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                List<SaleSummary> items = List.of();
                Integer page = null;
                Integer totalPages = null;
                Integer totalItems = null;
                Integer sum = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "items" -> items = Codecs.listOf(SaleSummary.CODEC).read(in);
                    case "page" -> page = Codecs.INT.read(in);
                    case "totalPages" -> totalPages = Codecs.INT.read(in);
                    case "totalItems" -> totalItems = Codecs.INT.read(in);
                    case "sum" -> sum = Codecs.INT.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new SalesPage(items, page, totalPages, totalItems, sum);
            }
        };
    }

    /** {@code GET /sales}. */
    public static final class Contract extends ActionContract<SaleQuery, SalesPage, Outcome> {

        private final ActionParam<Long> unitId = query("unit", ParamType.LONG,
                "Only the unit's; every one of the user's when absent").atLeast(1);
        private final ActionParam<SalePeriod> period = query("period", SalePeriod.PARAM,
                "A period ending today");
        private final ActionParam<String> from = query("from", ParamType.STRING,
                "The first day, YYYY-MM-DD; prevails over the period");
        private final ActionParam<String> to = query("to", ParamType.STRING, "The last day, YYYY-MM-DD");
        private final ActionParam<Long> sellerId = query("seller", ParamType.LONG, "Only the seller's").atLeast(1);
        private final ActionParam<PaymentMethod> method = query("method", PaymentMethod.PARAM, "Only those paid with the method");
        private final ActionParam<SaleStatus> status = query("status", SaleStatus.PARAM,
                "Only those of the status; every one but drafts when absent");
        private final ActionParam<Long> customerId = query("customer", ParamType.LONG,
                "Only the customer's").atLeast(1);
        private final ActionParam<String> search = query("q", ParamType.STRING,
                "The words to find, each in the number, the customer's or the seller's name");
        private final ActionParam<List<SortTerm<SaleSort>>> sort = sortList("sort", SaleSort.values(), 4, "The order; the newest first when none");
        private final ActionParam<Integer> page = query("page", ParamType.INT,
                "The page, from 0; past the last, the last; 0 when absent").atLeast(0);
        private final ActionParam<Integer> size = query("size", ParamType.INT,
                "How many rows a page has, 1 to 100; 25 when absent")
                .atLeast(1)
                .atMost(MAX_SIZE);

        private Contract() {
            super(HttpMethod.GET, "/sales", "sale",
                    "A page of sales, with the filters and the paid ones' sum",
                    ActionAnswer.of(SalesPage.CODEC, SalesPage.class),
                    SaleStructs.Error.UNIT_NOT_YOURS);
        }

        @Override
        protected void write(ActionRequest request, SaleQuery action) {
            request.set(this.unitId, action.unitId());
            request.set(this.period, action.period());
            request.set(this.from, action.from());
            request.set(this.to, action.to());
            request.set(this.sellerId, action.sellerId());
            request.set(this.method, action.method());
            request.set(this.status, action.status());
            request.set(this.customerId, action.customerId());
            request.set(this.search, action.search());
            request.set(this.sort, action.sort());
            request.set(this.page, action.page());
            request.set(this.size, action.size());
        }

        @Override
        protected SaleQuery read(ActionRequest request) {
            return new SaleQuery()
                    .withUnitId(request.get(this.unitId))
                    .withPeriod(request.get(this.period))
                    .withFrom(request.get(this.from))
                    .withTo(request.get(this.to))
                    .withSellerId(request.get(this.sellerId))
                    .withMethod(request.get(this.method))
                    .withStatus(request.get(this.status))
                    .withCustomerId(request.get(this.customerId))
                    .withSearch(request.get(this.search))
                    .withSort(request.get(this.sort))
                    .withPage(request.get(this.page))
                    .withSize(request.get(this.size));
        }

        @Override
        protected Outcome outcome(ApiReply<SalesPage> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
