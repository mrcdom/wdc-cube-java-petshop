package br.com.wdc.petshop.api.impl.sale;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.impl.Pages;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.sale.SaleQuery;
import br.com.wdc.petshop.api.sale.SaleQuery.SalesPage;
import br.com.wdc.petshop.domain.sale.SaleRepository;

/** A page of the sales of the caller's units, with the paid ones' sum. */
public final class SaleQueryImpl implements ApiImpl<SaleQuery, SalesPage> {

    @Override
    public SalesPage run(SaleQuery action, ApiContext context) {
        context.requireUser();
        var sales = SaleRepository.BEAN.get()
                .with(PetshopAmbients.of(context));
        var query = AuxSaleFilters.query(
                new AuxSaleFilters.Filters(action.unitId(), action.period(), action.from(), action.to(),
                        action.sellerId(), action.method(), action.status(), action.customerId(), action.search(),
                        action
                                .sort()),
                context);
        var total = sales.count(query.withSearch());
        var pages = Pages.of(action.page(), action.size(), SaleQuery.DEFAULT_SIZE, total);
        var rows = sales.fetch(query.withSearch()
                .withProjection(sales.rowProjection()), pages.offset(), pages.size())
                .stream()
                .map(AuxSaleRows::summaryOf)
                .toList();
        return new SalesPage(rows, pages.page(), pages.totalPages(), total, AuxSaleFilters.paidSum(sales, query
                .paidBeforeSearch()));
    }
}
