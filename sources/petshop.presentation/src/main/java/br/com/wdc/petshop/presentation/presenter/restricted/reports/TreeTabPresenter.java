package br.com.wdc.petshop.presentation.presenter.restricted.reports;

import java.util.Map;

import br.com.wdc.framework.commons.function.ThrowingSupplier;
import br.com.wdc.petshop.api.report.ReportStructs.ReportNode;
import br.com.wdc.petshop.api.report.TreeReportGet;

/**
 * A tab of a tree: the revenue over the catalog (catalog), the top products in the top categories (top), the stock's
 * value (stock), the visited pets by species and breed (pets).
 */
class TreeTabPresenter extends ReportTabPresenter<TreeReportScope, ReportNode> {

    /** The report of each tab. */
    static final Map<String, String> TREES = Map.of("catalog", "catalog", "top", "top-products", "stock",
            "stock-value", "pets", "pets-by-species");

    private final String kind;

    TreeTabPresenter(ReportsPresenter owner, String kind) {
        this(owner, kind, new TreeReportScope());
    }

    private TreeTabPresenter(ReportsPresenter owner, String kind, TreeReportScope scope) {
        super(owner, scope, new TabState(scope.loading, scope.ready, scope.error, scope.onRetry));
        this.kind = kind;
        scope.kind.set(kind);
    }

    @Override
    protected ThrowingSupplier<ReportNode> fetch(TabContext context) {
        var name = TREES.get(this.kind);
        return () -> this.app.actions()
                .run(new TreeReportGet().withName(name)
                        .withUnitId(context.unitId())
                        .withPeriod(context.period()
                                .code()))
                .tree();
    }

    @Override
    protected void fill(ReportNode tree) {
        this.scope.tree.set(nodeOf(tree));
    }

    /** The action's node, as the scope draws it. */
    static ChartNode nodeOf(ReportNode node) {
        return new ChartNode(node.id(), node.kind(), node.name(), node.value(), node.customers(), node.children()
                .stream()
                .map(TreeTabPresenter::nodeOf)
                .toList());
    }
}
