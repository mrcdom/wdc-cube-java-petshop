package br.com.wdc.petshop.api.report;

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
import br.com.wdc.petshop.api.report.ReportStructs.ReportPeriod;
import br.com.wdc.petshop.api.sale.SaleStructs.PaymentMethod;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * The paid sales of a period: the revenue by day at each of the user's units (the units compared), and by payment
 * method and seller at the unit asked, or every one.
 */
public final class SalesReportGet implements ApiAction<SalesReportGet.Outcome> {

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final Long unitId;

    private final ReportPeriod period;

    public SalesReportGet() {
        this(null, null);
    }

    private SalesReportGet(Long unitId, ReportPeriod period) {
        this.unitId = unitId;
        this.period = period;
    }

    /** The unit; every one of the user's when absent. */
    public SalesReportGet withUnitId(Long unitId) {
        return new SalesReportGet(unitId, period);
    }

    public Long unitId() {
        return unitId;
    }

    /** The period, ending today; DAYS30 when absent. */
    public SalesReportGet withPeriod(ReportPeriod period) {
        return new SalesReportGet(unitId, period);
    }

    public ReportPeriod period() {
        return period;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param report the report
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(SalesReport report, ApiTiming timing) {
    }

    /**
     * The paid sales: by unit and day, by payment method, by seller
     *
     * @param units every unit of the user's
     * @param days each day of the period, at every unit of the user's
     * @param methods each method, at the unit asked (or every one)
     * @param sellers each seller, the largest first, at the unit asked (or every one)
     */
    @Schema(description = "The paid sales: by unit and day, by payment method, by seller")
    public record SalesReport(
            @Schema(description = "Every unit of the user's") List<UnitColumn> units,
            @Schema(description = "Each day of the period, at every unit of the user's") List<SalesDay> days,
            @Schema(description = "Each method, at the unit asked (or every one)") List<MethodTotal> methods,
            @Schema(description = "Each seller, the largest first, at the unit asked (or every one)")
                    List<SellerTotal> sellers) {

        public static final JsonCodec<SalesReport> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, SalesReport value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("units");
                Codecs.listOf(UnitColumn.CODEC).write(out, value.units);
                out.name("days");
                Codecs.listOf(SalesDay.CODEC).write(out, value.days);
                out.name("methods");
                Codecs.listOf(MethodTotal.CODEC).write(out, value.methods);
                out.name("sellers");
                Codecs.listOf(SellerTotal.CODEC).write(out, value.sellers);
                out.endObject();
            }

            @Override
            public SalesReport read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                List<UnitColumn> units = List.of();
                List<SalesDay> days = List.of();
                List<MethodTotal> methods = List.of();
                List<SellerTotal> sellers = List.of();
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "units" -> units = Codecs.listOf(UnitColumn.CODEC).read(in);
                    case "days" -> days = Codecs.listOf(SalesDay.CODEC).read(in);
                    case "methods" -> methods = Codecs.listOf(MethodTotal.CODEC).read(in);
                    case "sellers" -> sellers = Codecs.listOf(SellerTotal.CODEC).read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new SalesReport(units, days, methods, sellers);
            }
        };
    }

    /**
     * A unit of the revenue by day
     *
     * @param id the unit
     * @param name its name
     */
    @Schema(description = "A unit of the revenue by day")
    public record UnitColumn(
            @Schema(description = "The unit") Long id,
            @Schema(description = "Its name") String name) {

        public static final JsonCodec<UnitColumn> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, UnitColumn value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("id");
                Codecs.LONG.write(out, value.id);
                out.name("name");
                Codecs.STRING.write(out, value.name);
                out.endObject();
            }

            @Override
            public UnitColumn read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                Long id = null;
                String name = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "id" -> id = Codecs.LONG.read(in);
                    case "name" -> name = Codecs.STRING.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new UnitColumn(id, name);
            }
        };
    }

    /**
     * A day's paid revenue at each unit
     *
     * @param date the day, YYYY-MM-DD
     * @param values in cents, a unit each, in the order of units
     */
    @Schema(description = "A day's paid revenue at each unit")
    public record SalesDay(
            @Schema(description = "The day, YYYY-MM-DD") String date,
            @Schema(description = "In cents, a unit each, in the order of units") List<Long> values) {

        public static final JsonCodec<SalesDay> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, SalesDay value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("date");
                Codecs.STRING.write(out, value.date);
                out.name("values");
                Codecs.listOf(Codecs.LONG).write(out, value.values);
                out.endObject();
            }

            @Override
            public SalesDay read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                String date = null;
                List<Long> values = List.of();
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "date" -> date = Codecs.STRING.read(in);
                    case "values" -> values = Codecs.listOf(Codecs.LONG).read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new SalesDay(date, values);
            }
        };
    }

    /**
     * A payment method's paid revenue
     *
     * @param method the method
     * @param amount in cents
     */
    @Schema(description = "A payment method's paid revenue")
    public record MethodTotal(
            @Schema(description = "The method") PaymentMethod method,
            @Schema(description = "In cents") Long amount) {

        public static final JsonCodec<MethodTotal> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, MethodTotal value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("method");
                PaymentMethod.CODEC.write(out, value.method);
                out.name("amount");
                Codecs.LONG.write(out, value.amount);
                out.endObject();
            }

            @Override
            public MethodTotal read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                PaymentMethod method = null;
                Long amount = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "method" -> method = PaymentMethod.CODEC.read(in);
                    case "amount" -> amount = Codecs.LONG.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new MethodTotal(method, amount);
            }
        };
    }

    /**
     * A seller's paid sales
     *
     * @param sellerId the seller; 0 for none
     * @param name their name
     * @param amount in cents
     * @param count how many sales
     */
    @Schema(description = "A seller's paid sales")
    public record SellerTotal(
            @Schema(description = "The seller; 0 for none") Long sellerId,
            @Schema(description = "Their name") String name,
            @Schema(description = "In cents") Long amount,
            @Schema(description = "How many sales") Long count) {

        public static final JsonCodec<SellerTotal> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, SellerTotal value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("sellerId");
                Codecs.LONG.write(out, value.sellerId);
                out.name("name");
                Codecs.STRING.write(out, value.name);
                out.name("amount");
                Codecs.LONG.write(out, value.amount);
                out.name("count");
                Codecs.LONG.write(out, value.count);
                out.endObject();
            }

            @Override
            public SellerTotal read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                Long sellerId = null;
                String name = null;
                Long amount = null;
                Long count = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "sellerId" -> sellerId = Codecs.LONG.read(in);
                    case "name" -> name = Codecs.STRING.read(in);
                    case "amount" -> amount = Codecs.LONG.read(in);
                    case "count" -> count = Codecs.LONG.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new SellerTotal(sellerId, name, amount, count);
            }
        };
    }

    /** {@code GET /reports/sales}. */
    public static final class Contract extends ActionContract<SalesReportGet, SalesReport, Outcome> {

        private final ActionParam<Long> unitId = query("unit", ParamType.LONG,
                "The unit; every one of the user's when absent").atLeast(1);
        private final ActionParam<ReportPeriod> period = query("period", ReportPeriod.PARAM,
                "The period, ending today; DAYS30 when absent");

        private Contract() {
            super(HttpMethod.GET, "/reports/sales", "report",
                    "The paid sales of a period",
                    ActionAnswer.of(SalesReport.CODEC, SalesReport.class),
                    ReportStructs.Error.UNIT_NOT_YOURS);
        }

        @Override
        protected void write(ActionRequest request, SalesReportGet action) {
            request.set(this.unitId, action.unitId());
            request.set(this.period, action.period());
        }

        @Override
        protected SalesReportGet read(ActionRequest request) {
            return new SalesReportGet()
                    .withUnitId(request.get(this.unitId))
                    .withPeriod(request.get(this.period));
        }

        @Override
        protected Outcome outcome(ApiReply<SalesReport> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
