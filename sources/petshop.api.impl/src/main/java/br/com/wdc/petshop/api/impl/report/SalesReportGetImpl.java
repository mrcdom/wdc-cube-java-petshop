package br.com.wdc.petshop.api.impl.report;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.impl.Blocks;
import br.com.wdc.petshop.api.impl.Codes;
import br.com.wdc.petshop.api.report.ReportStructs;
import br.com.wdc.petshop.api.report.SalesReportGet;
import br.com.wdc.petshop.api.report.SalesReportGet.MethodTotal;
import br.com.wdc.petshop.api.report.SalesReportGet.SalesDay;
import br.com.wdc.petshop.api.report.SalesReportGet.SalesReport;
import br.com.wdc.petshop.api.report.SalesReportGet.SellerTotal;
import br.com.wdc.petshop.api.report.SalesReportGet.UnitColumn;
import br.com.wdc.petshop.api.sale.SaleStructs;
import br.com.wdc.petshop.domain.sale.PaymentMethod;
import br.com.wdc.petshop.domain.sale.SaleRepository;
import br.com.wdc.petshop.domain.unit.Unit;
import br.com.wdc.petshop.domain.unit.UnitCriteria;
import br.com.wdc.petshop.domain.unit.UnitRepository;
import br.com.wdc.petshop.domain.user.User;
import br.com.wdc.petshop.domain.user.UserCriteria;
import br.com.wdc.petshop.domain.user.UserRepository;

/**
 * The paid sales of a period: the revenue by day at each of the caller's units (the comparison between units is the
 * chain's), and by payment method and by seller at the unit asked, or every one.
 */
public final class SalesReportGetImpl implements ApiImpl<SalesReportGet, SalesReport> {

    @Override
    public SalesReport run(SalesReportGet action, ApiContext context) {
        var chain = AuxReportScope.of(null, action.period(), ReportStructs.DEFAULT_PERIOD, context);
        var scope = AuxReportScope.of(action.unitId(), action.period(), ReportStructs.DEFAULT_PERIOD, context);
        var sales = SaleRepository.BEAN.get()
                .with(scope.ambient());
        var units = unitsOf(chain.units());
        var index = new HashMap<Long, Integer>();
        for (var i = 0; i < units.size(); i++) {
            index.put(units.get(i)
                    .id(), i);
        }
        var byDay = new LinkedHashMap<String, long[]>();
        for (var day = chain.from(); !day.isAfter(chain.to()); day = day.plusDays(1)) {
            byDay.put(day.toString(), new long[units.size()]);
        }
        for (var totals : sales.totalsByDay(chain.paidSales())) {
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
        var methods = new LinkedHashMap<PaymentMethod, Long>();
        for (var method : PaymentMethod.values()) {
            methods.put(method, 0L);
        }
        sales.paymentTotals(scope.paidSales())
                .forEach(totals -> methods.merge(totals.method(), totals.amount(), Long::sum));
        var sellers = new LinkedHashMap<Long, long[]>();
        for (var totals : sales.totalsByDay(scope.paidSales())) {
            var sum = sellers.computeIfAbsent(totals.sellerId(), _ -> new long[2]);
            sum[0] += totals.total();
            sum[1] += totals.count();
        }
        var names = sellerNames(List.copyOf(sellers.keySet()));
        return new SalesReport(units, List.copyOf(days), methods.entrySet()
                .stream()
                .map(each -> new MethodTotal(Codes.as(SaleStructs.PaymentMethod.class, each.getKey()), each
                        .getValue()))
                .toList(),
                sellers.entrySet()
                        .stream()
                        .map(each -> new SellerTotal(each.getKey(), names.getOrDefault(each.getKey(), ""), each
                                .getValue()[0], each.getValue()[1]))
                        .sorted(Comparator.comparing(SellerTotal::amount)
                                .reversed())
                        .toList());
    }

    /** The units, with their names, by key. */
    static List<UnitColumn> unitsOf(List<Long> ids) {
        var pv = ProjectionValues.INSTANCE;
        return UnitRepository.BEAN.get()
                .fetch(new UnitCriteria().unitId()
                        .in(ids)
                        .withProjection(new Unit().withId(pv.i64)
                                .withName(pv.str)),
                        0, Blocks.SIZE)
                .stream()
                .sorted(Comparator.comparing(Unit::id))
                .map(unit -> new UnitColumn(unit.id(), unit.name()))
                .toList();
    }

    private static Map<Long, String> sellerNames(List<Long> ids) {
        var names = new HashMap<Long, String>();
        if (!ids.isEmpty()) {
            var pv = ProjectionValues.INSTANCE;
            UserRepository.BEAN.get()
                    .fetch(new UserCriteria().userId()
                            .in(ids)
                            .withProjection(new User().withId(pv.i64)
                                    .withName(pv.str)),
                            0, Blocks.SIZE)
                    .forEach(user -> names.put(user.id(), user.name()));
        }
        return names;
    }
}
