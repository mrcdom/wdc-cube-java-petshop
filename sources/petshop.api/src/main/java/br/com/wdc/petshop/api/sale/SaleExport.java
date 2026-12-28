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

/** Every sale of the query, in its order, up to {@link #MOST}: what an export writes. The same filters as the list. */
public final class SaleExport implements ApiAction<SaleExport.Outcome> {

    /** The most sales an export brings. */
    public static final int MOST = 20_000;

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

    public SaleExport() {
        this(null, null, null, null, null, null, null, null, null, null);
    }

    private SaleExport(Long unitId, SalePeriod period, String from, String to, Long sellerId, PaymentMethod method,
            SaleStatus status, Long customerId, String search, List<SortTerm<SaleSort>> sort) {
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
    }

    /** Only the unit's; every one of the user's when absent. */
    public SaleExport withUnitId(Long unitId) {
        return new SaleExport(unitId, period, from, to, sellerId, method, status, customerId, search, sort);
    }

    public Long unitId() {
        return unitId;
    }

    /** A period ending today. */
    public SaleExport withPeriod(SalePeriod period) {
        return new SaleExport(unitId, period, from, to, sellerId, method, status, customerId, search, sort);
    }

    public SalePeriod period() {
        return period;
    }

    /** The first day, YYYY-MM-DD; prevails over the period. */
    public SaleExport withFrom(String from) {
        return new SaleExport(unitId, period, from, to, sellerId, method, status, customerId, search, sort);
    }

    public String from() {
        return from;
    }

    /** The last day, YYYY-MM-DD. */
    public SaleExport withTo(String to) {
        return new SaleExport(unitId, period, from, to, sellerId, method, status, customerId, search, sort);
    }

    public String to() {
        return to;
    }

    /** Only the seller's. */
    public SaleExport withSellerId(Long sellerId) {
        return new SaleExport(unitId, period, from, to, sellerId, method, status, customerId, search, sort);
    }

    public Long sellerId() {
        return sellerId;
    }

    /** Only those paid with the method. */
    public SaleExport withMethod(PaymentMethod method) {
        return new SaleExport(unitId, period, from, to, sellerId, method, status, customerId, search, sort);
    }

    public PaymentMethod method() {
        return method;
    }

    /** Only those of the status; every one but drafts when absent. */
    public SaleExport withStatus(SaleStatus status) {
        return new SaleExport(unitId, period, from, to, sellerId, method, status, customerId, search, sort);
    }

    public SaleStatus status() {
        return status;
    }

    /** Only the customer's. */
    public SaleExport withCustomerId(Long customerId) {
        return new SaleExport(unitId, period, from, to, sellerId, method, status, customerId, search, sort);
    }

    public Long customerId() {
        return customerId;
    }

    /** The words to find, each in the number, the customer's or the seller's name. */
    public SaleExport withSearch(String search) {
        return new SaleExport(unitId, period, from, to, sellerId, method, status, customerId, search, sort);
    }

    public String search() {
        return search;
    }

    /** The order; the newest first when none. */
    public SaleExport withSort(List<SortTerm<SaleSort>> sort) {
        return new SaleExport(unitId, period, from, to, sellerId, method, status, customerId, search, sort);
    }

    public List<SortTerm<SaleSort>> sort() {
        return sort;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param rows the sales
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(SalesExport rows, ApiTiming timing) {
    }

    /**
     * Every sale of a query, up to the most an export brings
     *
     * @param items the sales, in the order asked
     * @param total how many the query has
     * @param sum the paid ones' total, before the search, in cents
     */
    @Schema(description = "Every sale of a query, up to the most an export brings")
    public record SalesExport(
            @Schema(description = "The sales, in the order asked") List<SaleSummary> items,
            @Schema(description = "How many the query has") Integer total,
            @Schema(description = "The paid ones' total, before the search, in cents") Integer sum) {

        public static final JsonCodec<SalesExport> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, SalesExport value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("items");
                Codecs.listOf(SaleSummary.CODEC).write(out, value.items);
                out.name("total");
                Codecs.INT.write(out, value.total);
                out.name("sum");
                Codecs.INT.write(out, value.sum);
                out.endObject();
            }

            @Override
            public SalesExport read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                List<SaleSummary> items = List.of();
                Integer total = null;
                Integer sum = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "items" -> items = Codecs.listOf(SaleSummary.CODEC).read(in);
                    case "total" -> total = Codecs.INT.read(in);
                    case "sum" -> sum = Codecs.INT.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new SalesExport(items, total, sum);
            }
        };
    }

    /** {@code GET /sales/export}. */
    public static final class Contract extends ActionContract<SaleExport, SalesExport, Outcome> {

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

        private Contract() {
            super(HttpMethod.GET, "/sales/export", "sale",
                    "Every sale of a query, for an export",
                    ActionAnswer.of(SalesExport.CODEC, SalesExport.class),
                    SaleStructs.Error.UNIT_NOT_YOURS);
        }

        @Override
        protected void write(ActionRequest request, SaleExport action) {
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
        }

        @Override
        protected SaleExport read(ActionRequest request) {
            return new SaleExport()
                    .withUnitId(request.get(this.unitId))
                    .withPeriod(request.get(this.period))
                    .withFrom(request.get(this.from))
                    .withTo(request.get(this.to))
                    .withSellerId(request.get(this.sellerId))
                    .withMethod(request.get(this.method))
                    .withStatus(request.get(this.status))
                    .withCustomerId(request.get(this.customerId))
                    .withSearch(request.get(this.search))
                    .withSort(request.get(this.sort));
        }

        @Override
        protected Outcome outcome(ApiReply<SalesExport> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
