package br.com.wdc.petshop.api.impl.supplier;

import br.com.wdc.framework.api.server.ApiRegistry;
import br.com.wdc.petshop.api.supplier.PurchaseOrderCreate;
import br.com.wdc.petshop.api.supplier.PurchaseOrderQuery;
import br.com.wdc.petshop.api.supplier.PurchaseOrderUpdate;
import br.com.wdc.petshop.api.supplier.SupplierCreate;
import br.com.wdc.petshop.api.supplier.SupplierDelete;
import br.com.wdc.petshop.api.supplier.SupplierGet;
import br.com.wdc.petshop.api.supplier.SupplierQuery;
import br.com.wdc.petshop.api.supplier.SupplierUpdate;

/** The implementations of the subject {@code supplier}. */
public final class SupplierApiImpls {

    private SupplierApiImpls() {
    }

    public static ApiRegistry register(ApiRegistry registry) {
        return registry.register(SupplierQuery.CONTRACT, SupplierQueryImpl::new)
                .register(SupplierGet.CONTRACT, SupplierGetImpl::new)
                .register(SupplierCreate.CONTRACT, SupplierCreateImpl::new)
                .register(SupplierUpdate.CONTRACT, SupplierUpdateImpl::new)
                .register(SupplierDelete.CONTRACT, SupplierDeleteImpl::new)
                .register(PurchaseOrderQuery.CONTRACT, PurchaseOrderQueryImpl::new)
                .register(PurchaseOrderCreate.CONTRACT, PurchaseOrderCreateImpl::new)
                .register(PurchaseOrderUpdate.CONTRACT, PurchaseOrderUpdateImpl::new);
    }
}
