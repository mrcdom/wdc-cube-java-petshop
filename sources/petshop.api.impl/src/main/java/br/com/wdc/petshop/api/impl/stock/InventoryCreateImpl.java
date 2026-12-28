package br.com.wdc.petshop.api.impl.stock;

import java.util.List;
import java.util.Map;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.impl.UserUnits;
import br.com.wdc.petshop.api.stock.InventoryCreate;
import br.com.wdc.petshop.api.stock.InventoryCreate.Adjusted;
import br.com.wdc.petshop.api.stock.InventoryCreate.Count;
import br.com.wdc.petshop.api.stock.StockStructs;
import br.com.wdc.petshop.domain.stocklevel.StockLevelKey;
import br.com.wdc.petshop.domain.stocklevel.StockLevelRepository;
import br.com.wdc.petshop.domain.stockmovement.StockMovementKind;

/** Applies an inventory count at one of the caller's units: each product whose stock differs, adjusted to the count. */
public final class InventoryCreateImpl implements ApiImpl<InventoryCreate, Adjusted> {

    @Override
    public Adjusted run(InventoryCreate action, ApiContext context) {
        context.requireRole(InventoryCreate.ROLES);
        var inventory = action.inventory();
        var unitId = UserUnits.chosen(inventory == null ? null : inventory.unitId(), context,
                StockStructs.Error.UNIT_NOT_YOURS);
        var ambient = PetshopAmbients.of(context);
        var levels = StockLevelRepository.BEAN.get()
                .with(ambient);
        var adjusted = 0;
        for (var count : inventory.counts() == null ? List.<Count>of() : inventory.counts()) {
            if (count == null || count.productId() == null || count.quantity() == null || count.quantity() < 0
                    || count.quantity() > 10 * AuxStockMovement.MAX_QUANTITY) {
                throw new ApiException(StockStructs.Error.INVALID_QUANTITY);
            }
            var level = levels.fetchById(new StockLevelKey(count.productId(), unitId), null);
            if (level == null) {
                throw new ApiException(StockStructs.Error.NO_STOCK, Map.of("id", String.valueOf(count.productId())));
            }
            if (level.quantity()
                    .equals(count.quantity())) {
                continue;
            }
            new AuxStockMovement(context).move(count.productId(), unitId, StockMovementKind.ADJUSTMENT,
                    count.quantity() - level
                            .quantity());
            adjusted++;
        }
        return new Adjusted(adjusted);
    }
}
