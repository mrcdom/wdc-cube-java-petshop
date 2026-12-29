package br.com.wdc.petshop.presentation.presenter.restricted.reports;

import java.util.List;

import br.com.wdc.framework.commons.function.ThrowingSupplier;
import br.com.wdc.petshop.api.report.ReportStructs.ReportNode;
import br.com.wdc.petshop.api.report.ReportStructs.ReportTree;
import br.com.wdc.petshop.api.report.TreeReportGet;
import br.com.wdc.petshop.api.report.VisitWeeksGet;
import br.com.wdc.petshop.api.report.VisitWeeksGet.VisitWeek;
import br.com.wdc.petshop.presentation.presenter.restricted.reports.ServicesReportScope.WeekRow;
import br.com.wdc.petshop.presentation.presenter.restricted.services.ServicesPresenter;

/** The services' tab: the done services' revenue by category, service and size, and the visits per week. */
class ServicesTabPresenter extends ReportTabPresenter<ServicesReportScope, ServicesTabPresenter.Loaded> {

    record Loaded(ReportNode revenue, List<VisitWeek> weeks) {
    }

    ServicesTabPresenter(ReportsPresenter owner) {
        this(owner, new ServicesReportScope());
    }

    private ServicesTabPresenter(ReportsPresenter owner, ServicesReportScope scope) {
        super(owner, scope, new TabState(scope.loading, scope.ready, scope.error, scope.onRetry));
        scope.categories.set(ServicesPresenter.CATEGORIES);
    }

    @Override
    protected ThrowingSupplier<Loaded> fetch(TabContext context) {
        return () -> {
            var actions = this.app.actions();
            var period = context.period()
                    .report();
            return new Loaded(actions.run(new TreeReportGet()
                    .withName(ReportTree.SERVICE_REVENUE)
                    .withUnitId(context.unitId())
                    .withPeriod(period))
                    .tree(),
                    actions.run(new VisitWeeksGet()
                            .withUnitId(context.unitId())
                            .withPeriod(period))
                            .weeks());
        };
    }

    @Override
    protected void fill(Loaded loaded) {
        this.scope.revenue.set(TreeTabPresenter.nodeOf(loaded.revenue()));
        this.scope.weeks.set(loaded.weeks()
                .stream()
                .map(week -> new WeekRow(week.week(), week.counts()))
                .toList());
    }
}
