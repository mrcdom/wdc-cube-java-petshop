package br.com.wdc.petshop.api.impl.sale;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.sale.SaleGet;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleDetail;

/** A sale of the caller's units, with its items. */
public final class SaleGetImpl implements ApiImpl<SaleGet, SaleDetail> {

    @Override
    public SaleDetail run(SaleGet action, ApiContext context) {
        context.requireUser();
        var sales = Repos.of(context).sales();
        return AuxSaleRows
                .detailOf(new AuxSaleLookup(context).find(action.saleId(), AuxSaleRows.detailProjection(sales)));
    }
}
