package br.com.wdc.petshop.api.impl.report;

import static br.com.wdc.framework.domain.projection.ProjectionValues.PV;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.framework.domain.criteria.Criterion;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.impl.visit.AuxSlotCheck;
import br.com.wdc.petshop.api.impl.visit.AuxVisitLookup;
import br.com.wdc.petshop.api.report.DashboardGet;
import br.com.wdc.petshop.api.report.DashboardGet.Alerts;
import br.com.wdc.petshop.api.report.DashboardGet.Banner;
import br.com.wdc.petshop.api.report.DashboardGet.DailyTotal;
import br.com.wdc.petshop.api.report.DashboardGet.Dashboard;
import br.com.wdc.petshop.api.report.DashboardGet.Goal;
import br.com.wdc.petshop.api.report.DashboardGet.SalesToday;
import br.com.wdc.petshop.api.report.DashboardGet.TopProduct;
import br.com.wdc.petshop.api.report.DashboardGet.VisitCounts;
import br.com.wdc.petshop.api.report.ReportStructs;
import br.com.wdc.petshop.api.visit.VisitStructs.VisitRow;
import br.com.wdc.petshop.api.impl.campaign.AuxCampaignBanners;
import br.com.wdc.petshop.domain.campaign.Campaign;
import br.com.wdc.petshop.domain.campaign.CampaignCriteria;
import br.com.wdc.petshop.domain.campaign.CampaignStatus;
import br.com.wdc.petshop.domain.filerecord.FileRecord;
import br.com.wdc.petshop.domain.product.Product;
import br.com.wdc.petshop.domain.product.ProductCriteria;
import br.com.wdc.petshop.domain.sale.SaleCriteria;
import br.com.wdc.petshop.domain.sale.SaleRepository;
import br.com.wdc.petshop.domain.sale.SaleStatus;
import br.com.wdc.petshop.domain.security.Profile;
import br.com.wdc.petshop.domain.service.Service;
import br.com.wdc.petshop.domain.service.ServiceCategory;
import br.com.wdc.petshop.domain.stocklevel.StockLevelCriteria;
import br.com.wdc.petshop.domain.unit.Unit;
import br.com.wdc.petshop.domain.unit.UnitCriteria;
import br.com.wdc.petshop.domain.unit.UnitHoliday;
import br.com.wdc.petshop.domain.unit.UnitHours;
import br.com.wdc.petshop.domain.user.User;
import br.com.wdc.petshop.domain.user.UserCriteria;
import br.com.wdc.petshop.domain.visit.Visit;
import br.com.wdc.petshop.domain.visit.VisitCriteria;
import br.com.wdc.petshop.domain.visit.VisitService;
import br.com.wdc.petshop.domain.visit.VisitStatus;

/**
 * The dashboard, as the TypeScript pet shop's {@code DashboardGetImpl}: today's visits and the professionals' occupancy
 * (booked minutes over their capacity, the reception's visits aside), today's and the month's paid sales, the period's
 * daily series and best sellers, the campaigns with a banner, the next visits and the stock's alerts.
 */
public final class DashboardGetImpl implements ApiCall<DashboardGet, Dashboard> {

    /** The best sellers, the next visits. */
    static final int TOP = 20;

    static final int NEXT = 8;

    /** How many campaigns on air the banners' card turns through: the newest. */
    static final int BANNERS = 5;

    /** How far ahead an expiry is an alert. */
    static final int EXPIRING_DAYS = 30;

    private final ApiContext context;

    private final Repos repos;

    DashboardGetImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public Dashboard run(DashboardGet action) {
        var scope = AuxReportScope.of(action.unitId(), action.period(), ReportStructs.DEFAULT_PERIOD, this.context);
        var today = scope.to();
        var todays = todaysVisits(scope);
        var units = unitsOf(scope);
        var sales = paidSales(scope);
        var goal = units.stream()
                .mapToLong(unit -> unit.monthlyGoal() == null ? 0 : unit.monthlyGoal())
                .sum();
        return new Dashboard(today.toString(), countsOf(todays), occupancyOf(units, todays, today), sales.today(),
                new Goal(goal, sales.monthRevenue()), sales.daily(), topProducts(scope), banners(), nextVisits(scope),
                alertsOf(scope));
    }

    /** Today's visits, with their services' kinds. */
    private List<Visit> todaysVisits(AuxReportScope scope) {
        var today = scope.to();
        return this.repos.visits()
                .fetch(new VisitCriteria()
                        .withUnitId(unitId -> unitId.in(scope.units()))
                        .withStart(start -> start.ge(today.atStartOfDay()))
                        .withStart(start -> start.lt(today.plusDays(1)
                                .atStartOfDay()))
                        .withProjection(todaysVisitProjection()));
    }

    private static VisitCounts countsOf(List<Visit> todays) {
        return new VisitCounts((long) todays.size(), count(todays, VisitStatus.READY, VisitStatus.PICKED_UP),
                count(todays, VisitStatus.IN_PROGRESS), count(todays, VisitStatus.SCHEDULED, VisitStatus.CONFIRMED),
                count(todays, VisitStatus.CANCELLED));
    }

    /** The units with their goals and hours, in one query. */
    private List<Unit> unitsOf(AuxReportScope scope) {
        return this.repos.units()
                .fetch(new UnitCriteria()
                        .withUnitId(unitId -> unitId.in(scope.units()))
                        .withProjection(unitProjection()));
    }

    /** The booked minutes over the capacity of who works at each unit today, 0 to 1. */
    private double occupancyOf(List<Unit> units, List<Visit> todays, LocalDate today) {
        var capacity = capacityOf(units, today);
        return capacity == 0 ? 0.0 : Math.min(1.0, bookedOf(todays) / (double) capacity);
    }

    /** The paid sales the dashboard sums: today's, the month's revenue, and the period's, day by day. */
    private record PaidSales(SalesToday today, long monthRevenue, List<DailyTotal> daily) {
    }

    /** The paid sales per day, from the earlier of the period's and the month's start, summed in the database. */
    private PaidSales paidSales(AuxReportScope scope) {
        var today = scope.to();
        var monthStart = today.withDayOfMonth(1);
        var from = monthStart.isBefore(scope.from()) ? monthStart : scope.from();
        var daily = new LinkedHashMap<String, long[]>();
        for (var day = scope.from(); !day.isAfter(today); day = day.plusDays(1)) {
            daily.put(day.toString(), new long[2]);
        }
        long todayCount = 0;
        long todayRevenue = 0;
        long monthRevenue = 0;
        for (var totals : this.repos.sales()
                .totalsByDay(new SaleCriteria()
                        .withUnitId(unitId -> unitId.in(scope.units()))
                        .withStatus(SaleStatus.PAID)
                        .withAt(at -> at.ge(from.atStartOfDay()))
                        .withAt(at -> at.lt(today.plusDays(1)
                                .atStartOfDay())))) {
            if (totals.day()
                    .equals(today)) {
                todayCount += totals.count();
                todayRevenue += totals.total();
            }
            if (!totals.day()
                    .isBefore(monthStart)) {
                monthRevenue += totals.total();
            }
            var row = daily.get(totals.day()
                    .toString());
            if (row != null) {
                row[0] += totals.total();
                row[1] += totals.count();
            }
        }
        var average = todayCount == 0 ? 0 : Math.round(todayRevenue / (double) todayCount);
        return new PaidSales(new SalesToday(todayCount, todayRevenue, average), monthRevenue, daily.entrySet()
                .stream()
                .map(each -> new DailyTotal(each.getKey(), each.getValue()[0], each.getValue()[1]))
                .toList());
    }

    /** The first {@value #NEXT} visits from now, still to happen. */
    private List<VisitRow> nextVisits(AuxReportScope scope) {
        var now = LocalDateTime.now(this.context.clock());
        return List.copyOf(new AuxVisitLookup(this.repos).rows(new VisitCriteria()
                .withUnitId(unitId -> unitId.in(scope.units()))
                .withStart(start -> start.ge(now))
                .withStatus(status -> status.in(VisitStatus.SCHEDULED, VisitStatus.CONFIRMED))
                .withOrderBy(VisitCriteria.OrderBy.BY_START), NEXT));
    }

    /** The stock's alerts: the low or out levels, and those expiring within {@value #EXPIRING_DAYS} days, in one query. */
    private Alerts alertsOf(AuxReportScope scope) {
        var counts = this.repos.stockLevels()
                .countEach(List.of(new StockLevelCriteria()
                        .withUnitId(unitId -> unitId.in(scope.units()))
                        .withAlert(alert -> alert.eq(true)),
                        new StockLevelCriteria()
                                .withUnitId(unitId -> unitId.in(scope.units()))
                                .withExpires(expires -> expires.le(scope.to()
                                        .plusDays(EXPIRING_DAYS)))));
        return new Alerts((long) counts.get(0), (long) counts.get(1));
    }

    /** One of today's visits: when, how it stands, and its services' kinds. */
    private static Visit todaysVisitProjection() {
        return new Visit()
                .withId(PV.i64)
                .withStart(LocalDateTime.MIN)
                .withEnd(LocalDateTime.MIN)
                .withStatus(VisitStatus.SCHEDULED)
                .withServices(PV.singletonList(new VisitService().withService(new Service()
                        .withId(PV.i64)
                        .withCategory(ServiceCategory.BATH)), null));
    }

    /** A unit's monthly goal, and its hours and holidays: whether and how long it is open today. */
    private static Unit unitProjection() {
        return new Unit()
                .withId(PV.i64)
                .withMonthlyGoal(PV.i64)
                .withHours(PV.singletonList(new UnitHours()
                        .withWeekday(PV.i32)
                        .withOpensAt(LocalTime.MIN)
                        .withClosesAt(LocalTime.MIN), null))
                .withHolidays(PV.singletonList(new UnitHoliday().withDay(LocalDate.MIN), null));
    }

    /**
     * The minutes the units' veterinarians and groomers work today: the open hours of each who works there today; the
     * professionals of every unit in one query.
     */
    private long capacityOf(List<Unit> units, LocalDate today) {
        var professionals = this.repos.users()
                .fetch(new UserCriteria()
                        .withUnitId(unitId -> unitId.in(units.stream()
                                .map(Unit::id)
                                .toList()))
                        .withProfile(profile -> profile.in(Profile.VETERINARIAN, Profile.GROOMER))
                        .withProjection(new User()
                                .withId(PV.i64)
                                .withProfile(Profile.MANAGER)
                                .withUnits(PV.singletonList(new Unit().withId(PV.i64), new UnitCriteria()))));
        long capacity = 0;
        for (var unit : units) {
            var hours = AuxSlotCheck.openHours(unit, today);
            if (hours != null) {
                var working = professionals.stream()
                        .filter(user -> AuxSlotCheck.workUnitOf(user, today) == unit.id())
                        .count();
                capacity += working * (hours.closes() - hours.opens());
            }
        }
        return capacity;
    }

    /** The minutes booked with a professional: the visits not cancelled, but those the front desk handles. */
    private static long bookedOf(List<Visit> todays) {
        long booked = 0;
        for (var visit : todays) {
            var first = visit.services() == null || visit.services()
                    .isEmpty() ? null
                            : visit.services()
                                    .get(0)
                                    .service();
            if (visit.status() != VisitStatus.CANCELLED && (first == null || first.category()
                    .handledBy() != Profile.RECEPTIONIST)) {
                // a visit's minutes as the schedule shows them, wall-clock: what a professional is booked for
                booked += ChronoUnit.MINUTES.between(visit.start(), visit.end()); // NOSONAR java:S8700
            }
        }
        return booked;
    }

    /** The best sellers by quantity, with their names. */
    private List<TopProduct> topProducts(AuxReportScope scope) {
        var sales = this.repos.sales();
        var byProduct = new LinkedHashMap<Long, long[]>();
        for (var totals : sales.productTotals(scope.paidSales())) {
            var sum = byProduct.computeIfAbsent(totals.productId(), _ -> new long[2]);
            sum[0] += totals.quantity();
            sum[1] += totals.revenue();
        }
        var best = byProduct.entrySet()
                .stream()
                .sorted(Comparator.comparing((Map.Entry<Long, long[]> each) -> each.getValue()[0])
                        .reversed())
                .limit(TOP)
                .toList();
        var named = new HashMap<Long, Product>();
        if (!best.isEmpty()) {
            this.repos.products()
                    .fetch(new ProductCriteria()
                            .withProductId(productId -> productId.in(best.stream()
                                    .map(Map.Entry::getKey)
                                    .toList()))
                            .withProjection(new Product()
                                    .withId(PV.i64)
                                    .withName(PV.str)
                                    .withLine(PV.str)))
                    .forEach(product -> named.put(product.id(), product));
        }
        return best.stream()
                .map(each -> {
                    var product = named.get(each.getKey());
                    var name = product == null ? "" : Objects.requireNonNullElse(product.name(), "");
                    var line = product == null || product.line() == null || product.line()
                            .isEmpty() ? name : product.line();
                    return new TopProduct(each.getKey(), name, line, each.getValue()[0], each.getValue()[1]);
                })
                .toList();
    }

    /**
     * The newest campaigns on air with a banner, up to {@value #BANNERS}: its file, or none when its key names no file
     * (the view draws it).
     */
    private List<Banner> banners() {
        var onAir = new CampaignCriteria()
                .withStatus(status -> status.ne(CampaignStatus.DRAFT))
                .withBannerId(Criterion::isNotNull)
                .withOrderBy(CampaignCriteria.OrderBy.NEWEST_FIRST)
                .withProjection(new Campaign()
                        .withId(PV.i64)
                        .withTitle(PV.str)
                        .withBanner(new FileRecord().withId(PV.i64)));
        var campaigns = this.repos.campaigns()
                .fetch(onAir, BANNERS);
        var files = AuxCampaignBanners.filesOf(this.repos, campaigns);
        return campaigns.stream()
                .map(campaign -> new Banner(campaign.id(), campaign.title(), files.get(campaign.banner()
                        .id())))
                .toList();
    }

    private static long count(List<Visit> visits, VisitStatus... statuses) {
        var wanted = List.of(statuses);
        return visits.stream()
                .filter(visit -> wanted.contains(visit.status()))
                .count();
    }
}
