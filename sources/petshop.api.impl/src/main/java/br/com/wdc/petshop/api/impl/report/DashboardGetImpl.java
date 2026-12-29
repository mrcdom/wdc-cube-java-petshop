package br.com.wdc.petshop.api.impl.report;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.framework.domain.projection.ProjectionValues;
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
import br.com.wdc.petshop.domain.PetshopAmbient;
import br.com.wdc.petshop.domain.campaign.Campaign;
import br.com.wdc.petshop.domain.campaign.CampaignCriteria;
import br.com.wdc.petshop.domain.campaign.CampaignRepository;
import br.com.wdc.petshop.domain.campaign.CampaignStatus;
import br.com.wdc.petshop.domain.filerecord.FileRecord;
import br.com.wdc.petshop.domain.product.Product;
import br.com.wdc.petshop.domain.product.ProductCriteria;
import br.com.wdc.petshop.domain.product.ProductRepository;
import br.com.wdc.petshop.domain.sale.SaleCriteria;
import br.com.wdc.petshop.domain.sale.SaleRepository;
import br.com.wdc.petshop.domain.sale.SaleStatus;
import br.com.wdc.petshop.domain.security.Profile;
import br.com.wdc.petshop.domain.service.Service;
import br.com.wdc.petshop.domain.service.ServiceCategory;
import br.com.wdc.petshop.domain.stocklevel.StockLevelCriteria;
import br.com.wdc.petshop.domain.stocklevel.StockLevelRepository;
import br.com.wdc.petshop.domain.unit.Unit;
import br.com.wdc.petshop.domain.unit.UnitCriteria;
import br.com.wdc.petshop.domain.unit.UnitHoliday;
import br.com.wdc.petshop.domain.unit.UnitHours;
import br.com.wdc.petshop.domain.unit.UnitRepository;
import br.com.wdc.petshop.domain.user.User;
import br.com.wdc.petshop.domain.user.UserCriteria;
import br.com.wdc.petshop.domain.user.UserRepository;
import br.com.wdc.petshop.domain.visit.Visit;
import br.com.wdc.petshop.domain.visit.VisitCriteria;
import br.com.wdc.petshop.domain.visit.VisitRepository;
import br.com.wdc.petshop.domain.visit.VisitService;
import br.com.wdc.petshop.domain.visit.VisitStatus;

/**
 * The dashboard, as the TypeScript pet shop's {@code DashboardGetImpl}: today's visits and the professionals'
 * occupancy (booked minutes over their capacity, the reception's visits aside), today's and the month's paid sales,
 * the period's daily series and best sellers, the campaigns with a banner, the next visits and the stock's alerts.
 */
public final class DashboardGetImpl implements ApiImpl<DashboardGet, Dashboard> {

    /** The best sellers, the next visits. */
    static final int TOP = 20;

    static final int NEXT = 8;

    /** How many campaigns on air the banners' card turns through: the newest. */
    static final int BANNERS = 5;

    /** How far ahead an expiry is an alert. */
    static final int EXPIRING_DAYS = 30;

    @Override
    public Dashboard run(DashboardGet action, ApiContext context) {
        var scope = AuxReportScope.of(action.unitId(), action.period(), ReportStructs.DEFAULT_PERIOD, context);
        var ambient = scope.ambient();
        var today = scope.to();
        var pv = ProjectionValues.INSTANCE;

        // today's visits, with their first service's category
        var visits = VisitRepository.BEAN.get()
                .with(ambient);
        var todays = visits.fetch(new VisitCriteria().unitId()
                .in(scope.units())
                .start()
                .ge(today.atStartOfDay())
                .start()
                .lt(today.plusDays(1)
                        .atStartOfDay())
                .withProjection(new Visit().withId(pv.i64)
                        .withStart(LocalDateTime.MIN)
                        .withEnd(LocalDateTime.MIN)
                        .withStatus(VisitStatus.SCHEDULED)
                        .withServices(pv.singletonList(new VisitService().withService(new Service().withId(pv.i64)
                                .withCategory(ServiceCategory.BATH)), null))));
        var counts = new VisitCounts((long) todays.size(), count(todays, VisitStatus.READY, VisitStatus.PICKED_UP),
                count(todays, VisitStatus.IN_PROGRESS), count(todays, VisitStatus.SCHEDULED, VisitStatus.CONFIRMED),
                count(todays, VisitStatus.CANCELLED));

        // the occupancy: the booked minutes over the capacity of who works at each unit today
        // the units with their hours, in one query: their goals, and when each is open today
        var units = UnitRepository.BEAN.get()
                .fetch(new UnitCriteria().unitId()
                        .in(scope.units())
                        .withProjection(new Unit().withId(pv.i64)
                                .withMonthlyGoal(pv.i64)
                                .withHours(pv.singletonList(new UnitHours().withWeekday(pv.i32)
                                        .withOpensAt(LocalTime.MIN)
                                        .withClosesAt(LocalTime.MIN), null))
                                .withHolidays(pv.singletonList(new UnitHoliday().withDay(LocalDate.MIN), null))));
        var capacity = capacityOf(units, today);
        var booked = bookedOf(todays);
        var occupancy = capacity == 0 ? 0.0 : Math.min(1.0, booked / (double) capacity);

        // the paid sales per day, from the earlier of the period's and the month's start
        var sales = SaleRepository.BEAN.get()
                .with(ambient);
        var monthStart = today.withDayOfMonth(1);
        var from = monthStart.isBefore(scope.from()) ? monthStart : scope.from();
        var daily = new LinkedHashMap<String, long[]>();
        for (var day = scope.from(); !day.isAfter(today); day = day.plusDays(1)) {
            daily.put(day.toString(), new long[2]);
        }
        long todayCount = 0;
        long todayRevenue = 0;
        long monthRevenue = 0;
        for (var totals : sales.totalsByDay(new SaleCriteria().unitId()
                .in(scope.units())
                .withStatus(SaleStatus.PAID)
                .at()
                .ge(from.atStartOfDay())
                .at()
                .lt(today.plusDays(1)
                        .atStartOfDay()))) {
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
        var goal = units.stream()
                .mapToLong(unit -> unit.monthlyGoal() == null ? 0 : unit.monthlyGoal())
                .sum();

        var top = topProducts(sales, scope, ambient);
        var campaigns = banners();

        // the next visits from now
        var now = LocalDateTime.now(context.clock());
        var nextIds = visits.fetch(new VisitCriteria().unitId()
                .in(scope.units())
                .start()
                .ge(now)
                .status()
                .in(VisitStatus.SCHEDULED, VisitStatus.CONFIRMED)
                .withOrderBy(VisitCriteria.OrderBy.BY_START)
                .withProjection(new Visit().withId(pv.i64)), 0, NEXT)
                .stream()
                .map(Visit::id)
                .toList();
        List<VisitRow> next = new ArrayList<>();
        if (!nextIds.isEmpty()) {
            var rows = new AuxVisitLookup(ambient).rows(new VisitCriteria().visitId()
                    .in(nextIds)
                    .withOrderBy(VisitCriteria.OrderBy.BY_START));
            next.addAll(rows);
        }

        // the stock's alerts
        var levels = StockLevelRepository.BEAN.get()
                .with(ambient);
        var alerts = new Alerts((long) levels.count(new StockLevelCriteria().unitId()
                .in(scope.units())
                .alert()
                .eq(true)), (long) levels.count(
                        new StockLevelCriteria().unitId()
                                .in(scope.units())
                                .expires()
                                .le(today.plusDays(EXPIRING_DAYS))));

        return new Dashboard(today.toString(), counts, occupancy, new SalesToday(todayCount, todayRevenue,
                todayCount == 0 ? 0 : Math.round(todayRevenue / (double) todayCount)), new Goal(goal, monthRevenue),
                daily.entrySet()
                        .stream()
                        .map(each -> new DailyTotal(each.getKey(), each.getValue()[0], each.getValue()[1]))
                        .toList(),
                top, campaigns, List.copyOf(next), alerts);
    }

    /**
     * The minutes the units' veterinarians and groomers work today: the open hours of each who works there today; the
     * professionals of every unit in one query.
     */
    private static long capacityOf(List<Unit> units, LocalDate today) {
        var pv = ProjectionValues.INSTANCE;
        var professionals = UserRepository.BEAN.get()
                .fetch(new UserCriteria().unitId()
                        .in(units.stream()
                                .map(Unit::id)
                                .toList())
                        .profile()
                        .in(Profile.VETERINARIAN, Profile.GROOMER)
                        .withProjection(new User().withId(pv.i64)
                                .withProfile(Profile.MANAGER)
                                .withUnits(pv.singletonList(new Unit().withId(pv.i64), new UnitCriteria()))));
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
    private static List<TopProduct> topProducts(SaleRepository sales, AuxReportScope scope, PetshopAmbient ambient) {
        var pv = ProjectionValues.INSTANCE;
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
        ProductRepository.BEAN.get()
                .with(ambient)
                .fetch(new ProductCriteria().productId()
                        .in(best.stream()
                                .map(Map.Entry::getKey)
                                .toList())
                        .withProjection(new Product().withId(pv.i64)
                                .withName(pv.str)
                                .withLine(pv.str)))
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
    private static List<Banner> banners() {
        var pv = ProjectionValues.INSTANCE;
        var onAir = new CampaignCriteria().status()
                .ne(CampaignStatus.DRAFT)
                .bannerId()
                .isNotNull()
                .withOrderBy(CampaignCriteria.OrderBy.NEWEST_FIRST)
                .withProjection(new Campaign().withId(pv.i64)
                        .withTitle(pv.str)
                        .withBanner(new FileRecord().withId(pv.i64)));
        var campaigns = CampaignRepository.BEAN.get()
                .fetch(onAir, BANNERS);
        var files = AuxCampaignBanners.filesOf(campaigns);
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
