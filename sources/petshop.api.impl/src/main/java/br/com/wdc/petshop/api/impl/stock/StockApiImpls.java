package br.com.wdc.petshop.api.impl.stock;

import br.com.wdc.framework.api.server.ApiRegistry;
import br.com.wdc.petshop.api.stock.InventoryCreate;
import br.com.wdc.petshop.api.stock.StockLevelUpdate;
import br.com.wdc.petshop.api.stock.StockMovementCreate;
import br.com.wdc.petshop.api.stock.StockMovementQuery;
import br.com.wdc.petshop.api.stock.StockQuery;

/** The implementations of the subject {@code stock}. */
public final class StockApiImpls {

    private StockApiImpls() {
    }

    public static ApiRegistry register(ApiRegistry registry) {
        return registry.register(StockQuery.CONTRACT, StockQueryImpl::new)
                .register(StockMovementQuery.CONTRACT, StockMovementQueryImpl::new)
                .register(StockMovementCreate.CONTRACT, StockMovementCreateImpl::new)
                .register(InventoryCreate.CONTRACT, InventoryCreateImpl::new)
                .register(StockLevelUpdate.CONTRACT, StockLevelUpdateImpl::new);
    }
}
