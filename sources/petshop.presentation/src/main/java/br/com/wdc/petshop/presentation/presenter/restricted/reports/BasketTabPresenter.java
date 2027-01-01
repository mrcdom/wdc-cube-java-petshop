package br.com.wdc.petshop.presentation.presenter.restricted.reports;

import java.util.Objects;

import br.com.wdc.framework.commons.function.ThrowingSupplier;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.petshop.api.report.BasketGet;
import br.com.wdc.petshop.api.report.BasketGet.BasketGraph;
import br.com.wdc.petshop.api.report.BasketGet.BasketLink;
import br.com.wdc.petshop.presentation.presenter.restricted.reports.BasketReportScope.BasketNode;

/** The basket's tab: a product (the best seller, or the one put at the center) and those sold with it. */
class BasketTabPresenter extends ReportTabPresenter<BasketReportScope, BasketGraph> {

    /** The center product asked; {@code null}: the best seller. */
    private final Prop<Long> product = state("product");

    BasketTabPresenter(ReportsPresenter owner) {
        this(owner, new BasketReportScope());
    }

    private BasketTabPresenter(ReportsPresenter owner, BasketReportScope scope) {
        super(owner, scope, new TabState(scope.loading, scope.ready, scope.error, scope.onRetry));
        scope.onCenter.bind(this::onCenter);
    }

    @Override
    protected void readParameters(ReportsKeys keys) {
        this.product.set(keys.product());
    }

    @Override
    void publishParameters(ReportsKeys keys) {
        keys.withProduct(this.product.get());
    }

    @Override
    protected String signature() {
        return super.signature() + "|" + this.product.get();
    }

    private void onCenter(Long productId) {
        if (productId != null && productId > 0 && !Objects.equals(productId, this.product.get())) {
            this.product.set(productId);
            reload();
        }
    }

    @Override
    protected ThrowingSupplier<BasketGraph> fetch(TabContext context) {
        var askedProduct = this.product.get();
        return () -> this.app.actions()
                .run(new BasketGet()
                        .withUnitId(context.unitId())
                        .withPeriod(context.period().report())
                        .withProductId(askedProduct))
                .graph();
    }

    @Override
    protected void fill(BasketGraph graph) {
        this.scope.nodes.set(graph.nodes()
                .stream()
                .map(node -> new BasketNode(node.id(), node.name(), node.center(), graph.links()
                        .stream()
                        .filter(link -> link.target()
                                .equals(node.id()))
                        .mapToLong(BasketLink::weight)
                        .sum()))
                .toList());
        this.scope.centerName.set(graph.nodes()
                .stream()
                .filter(node -> Boolean.TRUE.equals(node.center()))
                .map(BasketGet.BasketNode::name)
                .findFirst()
                .orElse(""));
    }
}
