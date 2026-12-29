package br.com.wdc.petshop.api.impl.report;

import static br.com.wdc.framework.domain.projection.ProjectionValues.PV;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.petshop.api.impl.Codes;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.report.ReportStructs;
import br.com.wdc.petshop.api.report.SalesReportGet;
import br.com.wdc.petshop.api.report.SalesReportGet.MethodTotal;
import br.com.wdc.petshop.api.report.SalesReportGet.SalesDay;
import br.com.wdc.petshop.api.report.SalesReportGet.SalesReport;
import br.com.wdc.petshop.api.report.SalesReportGet.SellerTotal;
import br.com.wdc.petshop.api.report.SalesReportGet.UnitColumn;
import br.com.wdc.petshop.api.sale.SaleStructs;
import br.com.wdc.petshop.domain.sale.PaymentMethod;
import br.com.wdc.petshop.domain.unit.Unit;
import br.com.wdc.petshop.domain.unit.UnitCriteria;
import br.com.wdc.petshop.domain.user.User;
import br.com.wdc.petshop.domain.user.UserCriteria;

/**
 * The paid sales of a period: the revenue by day at each of the caller's units (the comparison between units is the
 * chain's), and by payment method and by seller at the unit asked, or every one.
 */
public final class SalesReportGetImpl implements ApiCall<SalesReportGet, SalesReport> {

    private final ApiContext context;

    private final Repos repos;

    SalesReportGetImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public SalesReport run(SalesReportGet action) {
        var chain = AuxReportScope.of(null, action.period(), ReportStructs.DEFAULT_PERIOD, this.context);
        var scope = AuxReportScope.of(action.unitId(), action.period(), ReportStructs.DEFAULT_PERIOD, this.context);
        var units = unitsOf(chain.units());
        return new SalesReport(units, daysOf(chain, units), methodsOf(scope), sellersOf(scope));
    }

    /** The chain's revenue day by day, a column per unit, in {@code units}' order. */
    private List<SalesDay> daysOf(AuxReportScope chain, List<UnitColumn> units) {
        var index = new HashMap<Long, Integer>();
        for (var i = 0; i < units.size(); i++) {
            index.put(units.get(i)
                    .id(), i);
        }
        var byDay = new LinkedHashMap<String, long[]>();
        for (var day = chain.from(); !day.isAfter(chain.to()); day = day.plusDays(1)) {
            byDay.put(day.toString(), new long[units.size()]);
        }
        for (var totals : this.repos.sales()
                .totalsByDay(chain.paidSales())) {
            var row = byDay.get(totals.day()
                    .toString());
            var at = index.get(totals.unitId());
            if (row != null && at != null) {
                row[at] += totals.total();
            }
        }
        var days = new ArrayList<SalesDay>();
        byDay.forEach((day, values) -> days.add(new SalesDay(day, java.util.Arrays.stream(values)
                .boxed()
                .toList())));
        return List.copyOf(days);
    }

    /** The revenue by payment method, every method (none: 0). */
    private List<MethodTotal> methodsOf(AuxReportScope scope) {
        var methods = new LinkedHashMap<PaymentMethod, Long>();
        for (var method : PaymentMethod.values()) {
            methods.put(method, 0L);
        }
        this.repos.sales()
                .paymentTotals(scope.paidSales())
                .forEach(totals -> methods.merge(totals.method(), totals.amount(), Long::sum));
        return methods.entrySet()
                .stream()
                .map(each -> new MethodTotal(Codes.as(SaleStructs.PaymentMethod.class, each.getKey()), each
                        .getValue()))
                .toList();
    }

    /** The revenue and the sales of each seller, the most first, with their names. */
    private List<SellerTotal> sellersOf(AuxReportScope scope) {
        var sellers = new LinkedHashMap<Long, long[]>();
        for (var totals : this.repos.sales()
                .totalsByDay(scope.paidSales())) {
            var sum = sellers.computeIfAbsent(totals.sellerId(), _ -> new long[2]);
            sum[0] += totals.total();
            sum[1] += totals.count();
        }
        var names = sellerNames(List.copyOf(sellers.keySet()));
        return sellers.entrySet()
                .stream()
                .map(each -> new SellerTotal(each.getKey(), names.getOrDefault(each.getKey(), ""), each
                        .getValue()[0], each.getValue()[1]))
                .sorted(Comparator.comparing(SellerTotal::amount)
                        .reversed())
                .toList();
    }

    /** The units, with their names, by key. */
    List<UnitColumn> unitsOf(List<Long> ids) {
        return this.repos.units()
                .fetch(new UnitCriteria()
                        .withUnitId(unitId -> unitId.in(ids))
                        .withProjection(new Unit()
                                .withId(PV.i64)
                                .withName(PV.str)))
                .stream()
                .sorted(Comparator.comparing(Unit::id))
                .map(unit -> new UnitColumn(unit.id(), unit.name()))
                .toList();
    }

    private Map<Long, String> sellerNames(List<Long> ids) {
        var names = new HashMap<Long, String>();
        if (!ids.isEmpty()) {
            this.repos.users()
                    .fetch(new UserCriteria()
                            .withUserId(userId -> userId.in(ids))
                            .withProjection(new User()
                                    .withId(PV.i64)
                                    .withName(PV.str)))
                    .forEach(user -> names.put(user.id(), user.name()));
        }
        return names;
    }
}
