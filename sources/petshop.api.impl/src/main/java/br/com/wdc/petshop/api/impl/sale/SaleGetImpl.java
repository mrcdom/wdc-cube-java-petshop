package br.com.wdc.petshop.api.impl.sale;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.sale.SaleGet;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleDetail;
import br.com.wdc.petshop.domain.sale.SaleRepository;

/** A sale of the caller's units, with its items. */
public final class SaleGetImpl implements ApiImpl<SaleGet, SaleDetail> {

    @Override
    public SaleDetail run(SaleGet action, ApiContext context) {
        context.requireUser();
        var sales = SaleRepository.BEAN.get()
                .with(PetshopAmbients.of(context));
        return AuxSaleRows
                .detailOf(new AuxSaleLookup(context).find(action.saleId(), AuxSaleRows.detailProjection(sales)));
    }
}
