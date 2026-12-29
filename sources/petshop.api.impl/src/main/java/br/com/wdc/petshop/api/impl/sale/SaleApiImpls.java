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
        return registry.register(SaleQuery.CONTRACT, SaleQueryImpl::new)
                .register(SaleExport.CONTRACT, SaleExportImpl::new)
                .register(SaleGet.CONTRACT, SaleGetImpl::new)
                .register(SaleUpdate.CONTRACT, SaleUpdateImpl::new)
                .register(SaleReceiptGet.CONTRACT, SaleReceiptGetImpl::new)
                .register(SaleCreate.CONTRACT, SaleCreateImpl::new)
                .register(PaymentAuthorize.CONTRACT, PaymentAuthorizeImpl::new);
    }
}
