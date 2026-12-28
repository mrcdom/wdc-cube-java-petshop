package br.com.wdc.petshop.api.impl.sale;

import br.com.wdc.framework.api.server.ApiRegistry;
import br.com.wdc.petshop.api.sale.PaymentAuthorize;
import br.com.wdc.petshop.api.sale.SaleCreate;
import br.com.wdc.petshop.api.sale.SaleExport;
import br.com.wdc.petshop.api.sale.SaleGet;
import br.com.wdc.petshop.api.sale.SaleQuery;
import br.com.wdc.petshop.api.sale.SaleReceiptGet;
import br.com.wdc.petshop.api.sale.SaleUpdate;

/** The implementations of the subject {@code sale}. */
public final class SaleApiImpls {

    private SaleApiImpls() {
    }

    public static ApiRegistry register(ApiRegistry registry) {
        return registry.register(SaleQuery.CONTRACT, new SaleQueryImpl())
                .register(SaleExport.CONTRACT, new SaleExportImpl())
                .register(SaleGet.CONTRACT, new SaleGetImpl())
                .register(SaleUpdate.CONTRACT, new SaleUpdateImpl())
                .register(SaleReceiptGet.CONTRACT, new SaleReceiptGetImpl())
                .register(SaleCreate.CONTRACT, new SaleCreateImpl())
                .register(PaymentAuthorize.CONTRACT, new PaymentAuthorizeImpl());
    }
}
