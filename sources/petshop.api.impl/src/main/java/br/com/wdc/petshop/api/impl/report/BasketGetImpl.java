package br.com.wdc.petshop.api.impl.report;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.report.BasketGet;
import br.com.wdc.petshop.api.report.BasketGet.BasketGraph;
import br.com.wdc.petshop.api.report.BasketGet.BasketLink;
import br.com.wdc.petshop.api.report.BasketGet.BasketNode;
import br.com.wdc.petshop.api.report.ReportStructs;
import br.com.wdc.petshop.api.report.ReportStructs.ReportPeriod;
import br.com.wdc.petshop.domain.product.Product;
import br.com.wdc.petshop.domain.product.ProductRepository;
import br.com.wdc.petshop.domain.sale.SaleRepository;

/**
 * The products on the paid sales of one (by default, the one on the most item lines, the first to appear on a tie),
 * the 12 on the most lines.
 */
public final class BasketGetImpl implements ApiImpl<BasketGet, BasketGraph> {

    /** The products the basket shows besides the center. */
    static final int MOST = 12;

    @Override
    public BasketGraph run(BasketGet action, ApiContext context) {
        var scope = AuxReportScope.of(action.unitId(), action.period(), ReportPeriod.DAYS90, context);
        var sales = SaleRepository.BEAN.get()
                .with(scope.ambient());
        var productId = action.productId();
        if (productId == null) {
            productId = lines(sales.productTotals(scope.paidSales())).entrySet()
                    .stream()
                    .max(Map.Entry.comparingByValue())
                    .map(Map.Entry::getKey)
                    .orElse(null);
        }
        var center = productId == null ? null
                : ProductRepository.BEAN.get()
                        .with(scope.ambient())
                        .fetchById(productId, new Product().withId(ProjectionValues.INSTANCE.i64)
                                .withName(ProjectionValues.INSTANCE.str));
        if (center == null) {
            throw new ApiException(ReportStructs.Error.PRODUCT_NOT_FOUND);
        }
        var centerId = center.id();
        var together = lines(sales.productTotals(scope.paidSales()
                .withProductId(centerId)));
        together.remove(centerId);
        var top = together.entrySet()
                .stream()
                .sorted(Map.Entry.<Long, Long>comparingByValue(Comparator.reverseOrder()))
                .limit(MOST)
                .toList();
        var names = scope.productNames(top.stream()
                .map(Map.Entry::getKey)
                .toList());
        var nodes = new ArrayList<BasketNode>();
        nodes.add(new BasketNode(centerId, center.name(), true));
        top.forEach(each -> nodes.add(new BasketNode(each.getKey(), names.getOrDefault(each.getKey(), ""), false)));
        return new BasketGraph(List.copyOf(nodes), top.stream()
                .map(each -> new BasketLink(centerId, each.getKey(), each.getValue()))
                .toList());
    }

    /** The item lines per product, in the order the products first appear. */
    private static Map<Long, Long> lines(List<br.com.wdc.petshop.domain.sale.SaleProductTotals> totals) {
        var lines = new LinkedHashMap<Long, Long>();
        totals.stream()
                .sorted(Comparator.comparing(br.com.wdc.petshop.domain.sale.SaleProductTotals::unitId)
                        .thenComparing(br.com.wdc.petshop.domain.sale.SaleProductTotals::firstSaleId))
                .forEach(each -> lines.merge(each.productId(), each.lines(), Long::sum));
        return lines;
    }
}
