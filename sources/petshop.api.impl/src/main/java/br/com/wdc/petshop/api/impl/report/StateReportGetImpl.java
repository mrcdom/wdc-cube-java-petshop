package br.com.wdc.petshop.api.impl.report;

import static br.com.wdc.framework.domain.projection.ProjectionValues.PV;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.report.ReportStructs;
import br.com.wdc.petshop.api.report.StateReportGet;
import br.com.wdc.petshop.api.report.StateReportGet.StateRow;
import br.com.wdc.petshop.domain.customer.CustomerCriteria;
import br.com.wdc.petshop.domain.unit.Unit;
import br.com.wdc.petshop.domain.unit.UnitCriteria;

/** The customers and the paid revenue of a period per state of the caller's units, by state. */
public final class StateReportGetImpl implements ApiCall<StateReportGet, List<StateRow>> {

    private final ApiContext context;

    private final Repos repos;

    StateReportGetImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public List<StateRow> run(StateReportGet action) {
        var scope = AuxReportScope.of(null, action.period(), ReportStructs.DEFAULT_PERIOD, this.context);
        var stateOf = new java.util.HashMap<Long, String>();
        this.repos.units()
                .fetch(new UnitCriteria()
                        .withUnitId(unitId -> unitId.in(scope.units()))
                        .withProjection(new Unit()
                                .withId(PV.i64)
                                .withState(PV.str)))
                .forEach(unit -> stateOf.put(unit.id(), unit.state()));
        Map<String, long[]> byState = new TreeMap<>();
        var customers = this.repos.customers();
        // each unit's customers, in one query
        var units = List.copyOf(scope.units());
        var counts = customers.countEach(units.stream()
                .map(unitId -> new CustomerCriteria().withUnitId(unitId))
                .toList());
        for (var i = 0; i < units.size(); i++) {
            if (counts.get(i) > 0) {
                byState.computeIfAbsent(stateOf.get(units.get(i)), _ -> new long[2])[0] += counts.get(i);
            }
        }
        for (var totals : this.repos.sales()
                .totalsByDay(scope.paidSales())) {
            byState.computeIfAbsent(stateOf.get(totals.unitId()), _ -> new long[2])[1] += totals.total();
        }
        return byState.entrySet()
                .stream()
                .map(each -> new StateRow(each.getKey(), each.getValue()[0], each.getValue()[1]))
                .toList();
    }
}
