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
        return registry.register(SalesReportGet.CONTRACT, SalesReportGetImpl::new)
                .register(StateReportGet.CONTRACT, StateReportGetImpl::new)
                .register(TreeReportGet.CONTRACT, TreeReportGetImpl::new)
                .register(VisitWeeksGet.CONTRACT, VisitWeeksGetImpl::new)
                .register(ReferralsGet.CONTRACT, ReferralsGetImpl::new)
                .register(BasketGet.CONTRACT, BasketGetImpl::new)
                .register(DashboardGet.CONTRACT, DashboardGetImpl::new);
    }
}
