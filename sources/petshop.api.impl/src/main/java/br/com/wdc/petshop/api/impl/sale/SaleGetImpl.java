package br.com.wdc.petshop.api.impl.sale;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.sale.SaleGet;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleDetail;

/** A sale of the caller's units, with its items. */
public final class SaleGetImpl implements ApiCall<SaleGet, SaleDetail> {

    private final ApiContext context;

    private final Repos repos;

    SaleGetImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public SaleDetail run(SaleGet action) {
        this.context.requireUser();
        var sales = this.repos.sales();
        return AuxSaleRows
                .detailOf(new AuxSaleLookup(this.context).find(action.saleId(), AuxSaleRows.detailProjection(sales)));
    }
}
