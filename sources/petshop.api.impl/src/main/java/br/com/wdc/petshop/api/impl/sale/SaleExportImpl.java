package br.com.wdc.petshop.api.impl.sale;

import java.util.ArrayList;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.sale.SaleExport;
import br.com.wdc.petshop.api.sale.SaleExport.SalesExport;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleSummary;

/** Every sale of the query, in its order, up to {@link SaleExport#MOST}, read a block at a time. */
public final class SaleExportImpl implements ApiCall<SaleExport, SalesExport> {

    /** The rows a read brings. */
    static final int BLOCK = 1000;

    private final ApiContext context;

    private final Repos repos;

    SaleExportImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public SalesExport run(SaleExport action) {
        this.context.requireUser();
        var sales = this.repos.sales();
        var query = AuxSaleFilters.query(
                new AuxSaleFilters.Filters(action.unitId(), action.period(), action.from(), action.to(),
                        action.sellerId(), action.method(), action.status(), action.customerId(), action.search(),
                        action
                                .sort()),
                this.context);
        var total = sales.count(query.withSearch());
        var criteria = query.withSearch()
                .withProjection(sales.rowProjection());
        var items = new ArrayList<SaleSummary>();
        for (var offset = 0; offset < Math.min(total, SaleExport.MOST); offset += BLOCK) {
            sales.fetch(criteria, offset, Math.min(BLOCK, SaleExport.MOST - offset))
                    .forEach(sale -> items.add(AuxSaleRows.summaryOf(sale)));
        }
        return new SalesExport(java.util.List.copyOf(items), total, AuxSaleFilters.paidSum(sales, query
                .paidBeforeSearch()));
    }
}
