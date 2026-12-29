package br.com.wdc.petshop.api.impl.report;

import static br.com.wdc.framework.domain.projection.ProjectionValues.PV;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.petshop.api.impl.Blocks;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.impl.UserUnits;
import br.com.wdc.petshop.api.report.ReportStructs;
import br.com.wdc.petshop.api.report.ReportStructs.ReportPeriod;
import br.com.wdc.petshop.domain.product.Product;
import br.com.wdc.petshop.domain.product.ProductCriteria;
import br.com.wdc.petshop.domain.sale.SaleCriteria;
import br.com.wdc.petshop.domain.sale.SaleStatus;
import br.com.wdc.petshop.domain.visit.VisitCriteria;

/**
 * What a report reads: the units (the one asked, one of the caller's, or every one of theirs), the period's days, and
 * the criteria of their paid sales and visits, and the names they show, in the request's ambient; as the TypeScript pet
 * shop's {@code report_mapping}.
 */
record AuxReportScope(List<Long> units, LocalDate from, LocalDate to, Repos repos) {

    /** The units asked, the period (its default when absent), today the last day. */
    static AuxReportScope of(Long unitId, ReportPeriod period, ReportPeriod defaultPeriod, ApiContext context) {
        context.requireUser();
        var mine = UserUnits.of(context);
        if (unitId != null && !mine.contains(unitId)) {
            throw new ApiException(ReportStructs.Error.UNIT_NOT_YOURS);
        }
        var today = context.today();
        return new AuxReportScope(unitId != null ? List.of(unitId) : mine,
                (period == null ? defaultPeriod : period).firstDay(today), today,
                Repos.of(context));
    }

    /** The paid sales of the units in the period. */
    SaleCriteria paidSales() {
        return new SaleCriteria()
                .withUnitId(unitId -> unitId.in(this.units))
                .withStatus(SaleStatus.PAID)
                .withAt(at -> at.ge(this.from.atStartOfDay()))
                .withAt(at -> at.lt(this.to.plusDays(1)
                        .atStartOfDay()));
    }

    /** The visits of the units in the period. */
    VisitCriteria visits() {
        return new VisitCriteria()
                .withUnitId(unitId -> unitId.in(this.units))
                .withStart(start -> start.ge(this.from.atStartOfDay()))
                .withStart(start -> start.lt(this.to.plusDays(1)
                        .atStartOfDay()));
    }

    /** The products' names, by key, in the request's language. */
    Map<Long, String> productNames(List<Long> ids) {
        var names = new HashMap<Long, String>();
        if (ids.isEmpty()) {
            return names;
        }
        var products = this.repos.products();
        Blocks.ofKeys(ids, block -> products.fetch(new ProductCriteria()
                .withProductId(productId -> productId.in(block))
                .withProjection(new Product()
                        .withId(PV.i64)
                        .withName(PV.str))))
                .forEach(product -> names.put(product.id(), product.name() == null ? "" : product.name()));
        return names;
    }

}
