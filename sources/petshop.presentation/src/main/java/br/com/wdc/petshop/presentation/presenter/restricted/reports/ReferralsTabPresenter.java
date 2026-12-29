package br.com.wdc.petshop.presentation.presenter.restricted.reports;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import br.com.wdc.framework.commons.function.ThrowingSupplier;
import br.com.wdc.petshop.api.report.ReferralsGet;
import br.com.wdc.petshop.api.report.ReferralsGet.Link;
import br.com.wdc.petshop.api.report.ReferralsGet.ReferralGraph;
import br.com.wdc.petshop.presentation.presenter.restricted.reports.ReferralsReportScope.ReferralNode;
import br.com.wdc.petshop.presentation.presenter.restricted.reports.ReferralsReportScope.TopReferrer;

/**
 * The referrals' tab: the graph shows the networks the action picks ({@link ReferralsGet#SMALLEST} customers or more, the
 * largest first, up to {@link ReferralsGet#MOST}); the list, the {@link ReferralsGet#TOP} who referred the most.
 */
class ReferralsTabPresenter extends ReportTabPresenter<ReferralsReportScope, ReferralGraph> {

    ReferralsTabPresenter(ReportsPresenter owner) {
        this(owner, new ReferralsReportScope());
    }

    private ReferralsTabPresenter(ReportsPresenter owner, ReferralsReportScope scope) {
        super(owner, scope, new TabState(scope.loading, scope.ready, scope.error, scope.onRetry));
    }

    /** The network does not depend on the period. */
    @Override
    protected String signature() {
        return String.valueOf(this.context.unitId());
    }

    @Override
    protected ThrowingSupplier<ReferralGraph> fetch(TabContext context) {
        return () -> this.app.actions()
                .run(new ReferralsGet().withUnitId(context.unitId()))
                .graph();
    }

    @Override
    protected void fill(ReferralGraph graph) {
        var s = this.scope;
        s.nodes.set(graph.nodes()
                .stream()
                .map(node -> new ReferralNode(node.id(), node.name(), node.referrals(), graph.links()
                        .stream()
                        .filter(link -> link.source()
                                .equals(node.id()))
                        .map(Link::target)
                        .toList()))
                .toList());
        s.top.set(graph.top()
                .stream()
                .map(node -> new TopReferrer(node.name(), node.referrals()))
                .toList());
        s.links.set(graph.linkCount()
                .intValue());
        s.people.set(graph.peopleCount()
                .intValue());
        s.shown.set(graph.nodes()
                .size());
    }
}
