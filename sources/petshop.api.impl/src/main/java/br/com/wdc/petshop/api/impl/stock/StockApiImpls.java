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
        return registry.register(StockQuery.CONTRACT, new StockQueryImpl())
                .register(StockMovementQuery.CONTRACT, new StockMovementQueryImpl())
                .register(StockMovementCreate.CONTRACT, new StockMovementCreateImpl())
                .register(InventoryCreate.CONTRACT, new InventoryCreateImpl())
                .register(StockLevelUpdate.CONTRACT, new StockLevelUpdateImpl());
    }
}
