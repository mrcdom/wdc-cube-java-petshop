package br.com.wdc.petshop.api.impl.report;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.impl.Blocks;
import br.com.wdc.petshop.api.report.ReportStructs;
import br.com.wdc.petshop.api.report.StateReportGet;
import br.com.wdc.petshop.api.report.StateReportGet.StateRow;
import br.com.wdc.petshop.domain.customer.CustomerCriteria;
import br.com.wdc.petshop.domain.customer.CustomerRepository;
import br.com.wdc.petshop.domain.sale.SaleRepository;
import br.com.wdc.petshop.domain.unit.Unit;
import br.com.wdc.petshop.domain.unit.UnitCriteria;
import br.com.wdc.petshop.domain.unit.UnitRepository;

/** The customers and the paid revenue of a period per state of the caller's units, by state. */
public final class StateReportGetImpl implements ApiImpl<StateReportGet, List<StateRow>> {

    @Override
    public List<StateRow> run(StateReportGet action, ApiContext context) {
        var scope = AuxReportScope.of(null, action.period(), ReportStructs.DEFAULT_PERIOD, context);
        var pv = ProjectionValues.INSTANCE;
        var stateOf = new java.util.HashMap<Long, String>();
        UnitRepository.BEAN.get()
                .fetch(new UnitCriteria().unitId()
                        .in(scope.units())
                        .withProjection(new Unit().withId(pv.i64)
                                .withState(pv.str)),
                        0, Blocks.SIZE)
                .forEach(unit -> stateOf.put(unit.id(), unit.state()));
        Map<String, long[]> byState = new TreeMap<>();
        var customers = CustomerRepository.BEAN.get()
                .with(scope.ambient());
        for (var unitId : scope.units()) {
            var count = customers.count(new CustomerCriteria().withUnitId(unitId));
            if (count > 0) {
                byState.computeIfAbsent(stateOf.get(unitId), _ -> new long[2])[0] += count;
            }
        }
        for (var totals : SaleRepository.BEAN.get()
                .with(scope.ambient())
                .totalsByDay(scope.paidSales())) {
            byState.computeIfAbsent(stateOf.get(totals.unitId()), _ -> new long[2])[1] += totals.total();
        }
        return byState.entrySet()
                .stream()
                .map(each -> new StateRow(each.getKey(), each.getValue()[0], each.getValue()[1]))
                .toList();
    }
}
