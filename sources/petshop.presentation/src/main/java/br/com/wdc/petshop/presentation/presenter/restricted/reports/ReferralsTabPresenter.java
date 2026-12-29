package br.com.wdc.petshop.presentation.presenter.restricted.reports;

import java.util.ArrayDeque;
import java.util.ArrayList;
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
 * The referrals' tab: the graph shows the networks of three customers or more, the largest first, up to 70 customers
 * (the loose pairs say nothing the list beside it does not); the list, the 5 who referred the most.
 */
class ReferralsTabPresenter extends ReportTabPresenter<ReferralsReportScope, ReferralGraph> {

    static final int SMALLEST = 3;

    static final int MOST = 70;

    static final int TOP = 5;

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
        var shown = largestGroups(graph);
        var s = this.scope;
        s.nodes.set(graph.nodes()
                .stream()
                .filter(node -> shown.contains(node.id()))
                .map(node -> new ReferralNode(node.id(), node.name(), node.referrals(), graph.links()
                        .stream()
                        .filter(link -> link.source()
                                .equals(node.id()))
                        .map(Link::target)
                        .toList()))
                .toList());
        s.top.set(graph.nodes()
                .stream()
                .sorted(Comparator.comparing(ReferralsGet.ReferralNode::referrals)
                        .reversed())
                .limit(TOP)
                .map(node -> new TopReferrer(node.name(), node.referrals()))
                .toList());
        s.links.set(graph.links()
                .size());
        s.people.set(graph.nodes()
                .size());
        s.shown.set(shown.size());
    }

    /** The customers of the networks of {@link #SMALLEST} or more, the largest first, up to {@link #MOST}. */
    static HashSet<Long> largestGroups(ReferralGraph graph) {
        var neighbors = new HashMap<Long, List<Long>>();
        for (var link : graph.links()) {
            neighbors.computeIfAbsent(link.source(), _ -> new ArrayList<>())
                    .add(link.target());
            neighbors.computeIfAbsent(link.target(), _ -> new ArrayList<>())
                    .add(link.source());
        }
        var seen = new HashSet<Long>();
        var groups = new ArrayList<List<Long>>();
        for (var node : graph.nodes()) {
            if (!seen.add(node.id())) {
                continue;
            }
            var group = networkOf(node.id(), neighbors, seen);
            if (group.size() >= SMALLEST) {
                groups.add(group);
            }
        }
        groups.sort(Comparator.<List<Long>>comparingInt(List::size)
                .reversed());
        var ids = new HashSet<Long>();
        for (var group : groups) {
            if (ids.size() + group.size() > MOST) {
                break;
            }
            ids.addAll(group);
        }
        return ids;
    }

    /** The customers linked to {@code start}, it included, each marked in {@code seen}. */
    private static List<Long> networkOf(long start, Map<Long, List<Long>> neighbors, Set<Long> seen) {
        var group = new ArrayList<Long>();
        var stack = new ArrayDeque<Long>();
        stack.push(start);
        while (!stack.isEmpty()) {
            var id = stack.pop();
            group.add(id);
            for (var next : neighbors.getOrDefault(id, List.of())) {
                if (seen.add(next)) {
                    stack.push(next);
                }
            }
        }
        return group;
    }
}
