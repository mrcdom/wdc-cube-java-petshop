package br.com.wdc.petshop.api.impl.report;

import br.com.wdc.framework.api.server.ApiRegistry;
import br.com.wdc.petshop.api.report.BasketGet;
import br.com.wdc.petshop.api.report.DashboardGet;
import br.com.wdc.petshop.api.report.ReferralsGet;
import br.com.wdc.petshop.api.report.SalesReportGet;
import br.com.wdc.petshop.api.report.StateReportGet;
import br.com.wdc.petshop.api.report.TreeReportGet;
import br.com.wdc.petshop.api.report.VisitWeeksGet;

/** The implementations of the subject {@code report}. */
public final class ReportApiImpls {

    private ReportApiImpls() {
    }

    public static ApiRegistry register(ApiRegistry registry) {
        return registry.register(SalesReportGet.CONTRACT, new SalesReportGetImpl())
                .register(StateReportGet.CONTRACT, new StateReportGetImpl())
                .register(TreeReportGet.CONTRACT, new TreeReportGetImpl())
                .register(VisitWeeksGet.CONTRACT, new VisitWeeksGetImpl())
                .register(ReferralsGet.CONTRACT, new ReferralsGetImpl())
                .register(BasketGet.CONTRACT, new BasketGetImpl())
                .register(DashboardGet.CONTRACT, new DashboardGetImpl());
    }
}
