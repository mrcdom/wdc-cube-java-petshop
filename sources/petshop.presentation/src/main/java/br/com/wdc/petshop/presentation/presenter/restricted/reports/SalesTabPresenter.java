package br.com.wdc.petshop.presentation.presenter.restricted.reports;

import java.util.Comparator;
import java.util.List;

import br.com.wdc.framework.commons.function.ThrowingSupplier;
import br.com.wdc.petshop.api.report.SalesReportGet;
import br.com.wdc.petshop.api.report.SalesReportGet.MethodTotal;
import br.com.wdc.petshop.api.report.SalesReportGet.SalesReport;
import br.com.wdc.petshop.presentation.presenter.restricted.reports.SalesReportScope.SalesDay;
import br.com.wdc.petshop.presentation.presenter.restricted.reports.SalesReportScope.Slice;
import br.com.wdc.petshop.presentation.presenter.restricted.reports.SalesReportScope.UnitSeries;

/** The sales' tab: the revenue by unit and day, by payment method, and the sellers' ranking by revenue or sales. */
class SalesTabPresenter extends ReportTabPresenter<SalesReportScope, SalesReport> {

    /** The sellers the ranking shows. */
    static final int SELLERS = 10;

    private SalesReport report;

    SalesTabPresenter(ReportsPresenter owner) {
        this(owner, new SalesReportScope());
    }

    private SalesTabPresenter(ReportsPresenter owner, SalesReportScope scope) {
        super(owner, scope, new TabState(scope.loading, scope.ready, scope.error, scope.onRetry));
        scope.onMetric.bind(this::onMetric);
    }

    @Override
    protected void readParameters(ReportsKeys keys) {
        if (keys.metric() != this.scope.metric.get()) {
            this.scope.metric.set(keys.metric());
            showSellers();
        }
    }

    @Override
    void publishParameters(ReportsKeys keys) {
        keys.withMetric(this.scope.metric.get());
    }

    /** Both figures are at hand: only the ranking changes. */
    private void onMetric(SalesMetric metric) {
        if (metric != null && metric != this.scope.metric.get()) {
            this.scope.metric.set(metric);
            showSellers();
        }
    }

    @Override
    protected ThrowingSupplier<SalesReport> fetch(TabContext context) {
        return () -> this.app.actions()
                .run(new SalesReportGet()
                        .withUnitId(context.unitId())
                        .withPeriod(context.period().report()))
                .report();
    }

    @Override
    protected void fill(SalesReport report) {
        this.report = report;
        var s = this.scope;
        s.units.set(report.units()
                .stream()
                .map(unit -> new UnitSeries(unit.id(), unit.name()))
                .toList());
        s.days.set(report.days()
                .stream()
                .map(day -> new SalesDay(day.date(), day.values()))
                .toList());
        s.methods.set(report.methods()
                .stream()
                .filter(method -> method.amount() > 0)
                .map(method -> new Slice(method.method()
                        .name(), method.amount()))
                .toList());
        s.total.set(report.methods()
                .stream()
                .mapToLong(MethodTotal::amount)
                .sum());
        showSellers();
    }

    private void showSellers() {
        if (this.report == null) {
            return;
        }
        var byCount = this.scope.metric.get() == SalesMetric.SALES;
        List<Slice> sellers = this.report.sellers()
                .stream()
                .map(seller -> new Slice(seller.name(), byCount ? seller.count() : seller.amount()))
                .sorted(Comparator.comparing((Slice slice) -> slice.value)
                        .reversed())
                .limit(SELLERS)
                .toList();
        this.scope.sellers.set(sellers);
    }
}
