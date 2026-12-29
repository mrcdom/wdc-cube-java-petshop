package br.com.wdc.petshop.api.impl.sale;

import java.util.Objects;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.sale.SaleQuery;
import br.com.wdc.petshop.api.sale.SaleQuery.SalesPage;

/** A page of the sales of the caller's units, with the paid ones' sum. */
public final class SaleQueryImpl implements ApiImpl<SaleQuery, SalesPage> {

    @Override
    public SalesPage run(SaleQuery action, ApiContext context) {
        context.requireUser();
        var sales = Repos.of(context).sales();
        var query = AuxSaleFilters.query(
                new AuxSaleFilters.Filters(action.unitId(), action.period(), action.from(), action.to(),
                        action.sellerId(), action.method(), action.status(), action.customerId(), action.search(),
                        action
                                .sort()),
                context);
        // past the last page, the last
        var asked = Objects.requireNonNullElse(action.page(), 0);
        var size = Objects.requireNonNullElse(action.size(), SaleQuery.DEFAULT_SIZE);
        var page = sales.fetchPage(query.withSearch()
                .withProjection(sales.rowProjection()), asked, size);
        var rows = page.items()
                .stream()
                .map(AuxSaleRows::summaryOf)
                .toList();
        var paid = AuxSaleFilters.paidSum(sales, query.paidBeforeSearch());
        return new SalesPage(rows, page.page(), page.totalPages(), page.totalItems(), paid);
    }
}
