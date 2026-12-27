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
        return registry.register(SupplierQuery.CONTRACT, new SupplierQueryImpl())
                .register(SupplierGet.CONTRACT, new SupplierGetImpl())
                .register(SupplierCreate.CONTRACT, new SupplierCreateImpl())
                .register(SupplierUpdate.CONTRACT, new SupplierUpdateImpl())
                .register(SupplierDelete.CONTRACT, new SupplierDeleteImpl())
                .register(PurchaseOrderQuery.CONTRACT, new PurchaseOrderQueryImpl())
                .register(PurchaseOrderCreate.CONTRACT, new PurchaseOrderCreateImpl())
                .register(PurchaseOrderUpdate.CONTRACT, new PurchaseOrderUpdateImpl());
    }
}
