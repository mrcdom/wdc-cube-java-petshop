package br.com.wdc.petshop.api.report;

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
import br.com.wdc.petshop.api.file.FileStructs.FileSummary;
import br.com.wdc.petshop.api.report.ReportStructs.ReportPeriod;
import br.com.wdc.petshop.api.visit.VisitStructs.VisitRow;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * The dashboard of the unit asked, or of every one of the user's: today's visits and the professionals' occupancy,
 * today's sales, the month's goal, the period's daily sales and best sellers, the campaigns on air, the next visits and
 * the stock's alerts, in one request.
 */
public final class DashboardGet implements ApiAction<DashboardGet.Outcome> {

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final Long unitId;

    private final ReportPeriod period;

    public DashboardGet() {
        this(null, null);
    }

    private DashboardGet(Long unitId, ReportPeriod period) {
        this.unitId = unitId;
        this.period = period;
    }

    /** The unit; every one of the user's when absent. */
    public DashboardGet withUnitId(Long unitId) {
        return new DashboardGet(unitId, period);
    }

    public Long unitId() {
        return unitId;
    }

    /** The period, ending today; DAYS30 when absent. */
    public DashboardGet withPeriod(ReportPeriod period) {
        return new DashboardGet(unitId, period);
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
     * @param dashboard the dashboard
     * @param timing    how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(Dashboard dashboard, ApiTiming timing) {
    }

    /**
     * The day's figures, the month's goal, and the period's
     *
     * @param date        today, YYYY-MM-DD
     * @param visits      today's visits
     * @param occupancy   today's booked minutes over the professionals' capacity, 0 to 1
     * @param sales       today's paid sales
     * @param goal        the month's goal
     * @param daily       each day of the period
     * @param topProducts the 20 most sold in the period
     * @param campaigns   the campaigns not drafts that have a banner
     * @param next        the next 8 visits scheduled or confirmed, from now
     * @param alerts      the stock's alerts
     */
    @Schema(description = "The day's figures, the month's goal, and the period's")
    @JsonRecord
    public record Dashboard(
            @Schema(description = "Today, YYYY-MM-DD") String date,
            @Schema(description = "Today's visits") VisitCounts visits,
            @Schema(description = "Today's booked minutes over the professionals' capacity, 0 to 1") Double occupancy,
            @Schema(description = "Today's paid sales") SalesToday sales,
            @Schema(description = "The month's goal") Goal goal,
            @Schema(description = "Each day of the period") List<DailyTotal> daily,
            @Schema(description = "The 20 most sold in the period") List<TopProduct> topProducts,
            @Schema(description = "The campaigns not drafts that have a banner") List<Banner> campaigns,
            @Schema(description = "The next 8 visits scheduled or confirmed, from now") List<VisitRow> next,
            @Schema(description = "The stock's alerts") Alerts alerts) {

        public static final JsonCodec<Dashboard> CODEC = DashboardGetDashboardCodec.INSTANCE;
    }

    /**
     * Today's visits by how they stand
     *
     * @param total      every one
     * @param done       ready or picked up
     * @param inProgress in progress
     * @param upcoming   scheduled or confirmed
     * @param cancelled  cancelled
     */
    @Schema(description = "Today's visits by how they stand")
    @JsonRecord
    public record VisitCounts(
            @Schema(description = "Every one") Long total,
            @Schema(description = "Ready or picked up") Long done,
            @Schema(description = "In progress") Long inProgress,
            @Schema(description = "Scheduled or confirmed") Long upcoming,
            @Schema(description = "Cancelled") Long cancelled) {

        public static final JsonCodec<VisitCounts> CODEC = DashboardGetVisitCountsCodec.INSTANCE;
    }

    /**
     * Today's paid sales
     *
     * @param count   how many
     * @param revenue in cents
     * @param ticket  the average sale, in cents
     */
    @Schema(description = "Today's paid sales")
    @JsonRecord
    public record SalesToday(
            @Schema(description = "How many") Long count,
            @Schema(description = "In cents") Long revenue,
            @Schema(description = "The average sale, in cents") Long ticket) {

        public static final JsonCodec<SalesToday> CODEC = DashboardGetSalesTodayCodec.INSTANCE;
    }

    /**
     * The month's goal
     *
     * @param monthly  the units' goals summed, in cents
     * @param achieved the month's paid revenue so far, in cents
     */
    @Schema(description = "The month's goal")
    @JsonRecord
    public record Goal(
            @Schema(description = "The units' goals summed, in cents") Long monthly,
            @Schema(description = "The month's paid revenue so far, in cents") Long achieved) {

        public static final JsonCodec<Goal> CODEC = DashboardGetGoalCodec.INSTANCE;
    }

    /**
     * A day's paid sales
     *
     * @param date    YYYY-MM-DD
     * @param revenue in cents
     * @param count   how many
     */
    @Schema(description = "A day's paid sales")
    @JsonRecord
    public record DailyTotal(
            @Schema(description = "YYYY-MM-DD") String date,
            @Schema(description = "In cents") Long revenue,
            @Schema(description = "How many") Long count) {

        public static final JsonCodec<DailyTotal> CODEC = DashboardGetDailyTotalCodec.INSTANCE;
    }

    /**
     * A best seller of the period
     *
     * @param id        the product
     * @param name      its name, in the request's language
     * @param shortName its line (kind and brand), or its name when it has none
     * @param quantity  how many sold
     * @param revenue   in cents
     */
    @Schema(description = "A best seller of the period")
    @JsonRecord
    public record TopProduct(
            @Schema(description = "The product") Long id,
            @Schema(description = "Its name, in the request's language") String name,
            @Schema(description = "Its line (kind and brand), or its name when it has none") String shortName,
            @Schema(description = "How many sold") Long quantity,
            @Schema(description = "In cents") Long revenue) {

        public static final JsonCodec<TopProduct> CODEC = DashboardGetTopProductCodec.INSTANCE;
    }

    /**
     * A campaign on air, with its banner
     *
     * @param id     the campaign
     * @param title  its title
     * @param banner its banner's file; null when the key names no file (the demonstration's: drawn)
     */
    @Schema(description = "A campaign on air, with its banner")
    @JsonRecord
    public record Banner(
            @Schema(description = "The campaign") Long id,
            @Schema(description = "Its title") String title,
            @Schema(description = "Its banner's file; null when the key names no file (the demonstration's: drawn)") FileSummary banner) {

        public static final JsonCodec<Banner> CODEC = DashboardGetBannerCodec.INSTANCE;
    }

    /**
     * The stock's alerts
     *
     * @param lowStock the levels low or out of stock
     * @param expiring the levels expiring within 30 days
     */
    @Schema(description = "The stock's alerts")
    @JsonRecord
    public record Alerts(
            @Schema(description = "The levels low or out of stock") Long lowStock,
            @Schema(description = "The levels expiring within 30 days") Long expiring) {

        public static final JsonCodec<Alerts> CODEC = DashboardGetAlertsCodec.INSTANCE;
    }

    /** {@code GET /dashboard}. */
    public static final class Contract extends ActionContract<DashboardGet, Dashboard, Outcome> {

        private final ActionParam<Long> unitId = query("unit", ParamType.LONG,
                "The unit; every one of the user's when absent").atLeast(1);
        private final ActionParam<ReportPeriod> period = query("period", ReportPeriod.PARAM,
                "The period, ending today; DAYS30 when absent");

        private Contract() {
            super(HttpMethod.GET, "/dashboard", "report",
                    "The dashboard",
                    ActionAnswer.of(Dashboard.CODEC, Dashboard.class),
                    ReportStructs.Error.UNIT_NOT_YOURS);
        }

        @Override
        protected void write(ActionRequest request, DashboardGet action) {
            request.set(this.unitId, action.unitId());
            request.set(this.period, action.period());
        }

        @Override
        protected DashboardGet read(ActionRequest request) {
            return new DashboardGet()
                    .withUnitId(request.get(this.unitId))
                    .withPeriod(request.get(this.period));
        }

        @Override
        protected Outcome outcome(ApiReply<Dashboard> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
