package br.com.wdc.petshop.presentation.presenter.restricted.reports;

import br.com.wdc.framework.commons.function.ThrowingSupplier;
import br.com.wdc.petshop.api.report.ReportStructs.ReportNode;
import br.com.wdc.petshop.api.report.ReportStructs.ReportTree;
import br.com.wdc.petshop.api.report.TreeReportGet;

/**
 * A tab of a tree: the revenue over the catalog (catalog), the top products in the top categories (top), the stock's
 * value (stock), the visited pets by species and breed (pets).
 */
class TreeTabPresenter extends ReportTabPresenter<TreeReportScope, ReportNode> {

    private final ReportTab kind;

    TreeTabPresenter(ReportsPresenter owner, ReportTab kind) {
        this(owner, kind, new TreeReportScope());
    }

    private TreeTabPresenter(ReportsPresenter owner, ReportTab kind, TreeReportScope scope) {
        super(owner, scope, new TabState(scope.loading, scope.ready, scope.error, scope.onRetry));
        this.kind = kind;
        scope.kind.set(kind);
    }

    @Override
    protected ThrowingSupplier<ReportNode> fetch(TabContext context) {
        var name = treeOf(this.kind);
        return () -> this.app.actions()
                .run(new TreeReportGet()
                        .withName(name)
                        .withUnitId(context.unitId())
                        .withPeriod(context.period().report()))
                .tree();
    }

    @Override
    protected void fill(ReportNode tree) {
        this.scope.tree.set(nodeOf(tree));
    }

    /** The report of a tab that draws a tree. */
    static ReportTree treeOf(ReportTab tab) {
        return switch (tab) {
        case CATALOG -> ReportTree.CATALOG;
        case TOP -> ReportTree.TOP_PRODUCTS;
        case STOCK -> ReportTree.STOCK_VALUE;
        case PETS -> ReportTree.PETS_BY_SPECIES;
        default -> throw new IllegalArgumentException("no tree: " + tab);
        };
    }

    /** The action's node, as the scope draws it. */
    static ChartNode nodeOf(ReportNode node) {
        return new ChartNode(node.id(), node.kind(), node.name(), node.value(), node.customers(), node.children()
                .stream()
                .map(TreeTabPresenter::nodeOf)
                .toList());
    }
}
