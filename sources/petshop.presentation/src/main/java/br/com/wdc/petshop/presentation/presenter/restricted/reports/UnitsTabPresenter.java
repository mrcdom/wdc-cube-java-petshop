package br.com.wdc.petshop.presentation.presenter.restricted.reports;

import java.util.List;

import br.com.wdc.framework.commons.function.ThrowingSupplier;
import br.com.wdc.petshop.api.report.StateReportGet;
import br.com.wdc.petshop.presentation.presenter.restricted.reports.UnitsReportScope.StateRow;

/** The units' tab: the customers and the revenue per state, over every unit of the user's (the chain's map). */
class UnitsTabPresenter extends ReportTabPresenter<UnitsReportScope, List<StateReportGet.StateRow>> {

    UnitsTabPresenter(ReportsPresenter owner) {
        this(owner, new UnitsReportScope());
    }

    private UnitsTabPresenter(ReportsPresenter owner, UnitsReportScope scope) {
        super(owner, scope, new TabState(scope.loading, scope.ready, scope.error, scope.onRetry));
        scope.onMetric.bind(this::onMetric);
    }

    @Override
    protected void readParameters(ReportsKeys keys) {
        this.scope.metric.set(keys.mapMetric());
    }

    @Override
    void publishParameters(ReportsKeys keys) {
        keys.withMapMetric(this.scope.metric.get());
    }

    private void onMetric(String metric) {
        if (metric != null && ReportsKeys.MAP_METRICS.contains(metric)) {
            this.scope.metric.set(metric);
        }
    }

    /** The map is the chain's: the unit does not change it. */
    @Override
    protected String signature() {
        return this.context.period()
                .code() + "|" + this.context.day();
    }

    @Override
    protected ThrowingSupplier<List<StateReportGet.StateRow>> fetch(TabContext context) {
        return () -> this.app.actions()
                .run(new StateReportGet().withPeriod(context.period()
                        .code()))
                .states();
    }

    @Override
    protected void fill(List<StateReportGet.StateRow> states) {
        this.scope.states.set(states.stream()
                .map(row -> new StateRow(row.state(), row.customers(), row.revenue()))
                .toList());
    }
}
