package br.com.wdc.petshop.api.impl.stock;

import java.util.List;
import java.util.Map;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.petshop.api.impl.UserUnits;
import br.com.wdc.petshop.api.stock.InventoryCreate;
import br.com.wdc.petshop.api.stock.InventoryCreate.Adjusted;
import br.com.wdc.petshop.api.stock.InventoryCreate.Count;
import br.com.wdc.petshop.api.stock.StockStructs;
import br.com.wdc.petshop.domain.stockmovement.StockMovementKind;

/** Applies an inventory count at one of the caller's units: each product whose stock differs, adjusted to the count. */
public final class InventoryCreateImpl implements ApiCall<InventoryCreate, Adjusted> {

    private final ApiContext context;

    InventoryCreateImpl(ApiContext context) {
        this.context = context;
    }

    @Override
    public Adjusted run(InventoryCreate action) {
        this.context.requireRole(InventoryCreate.ROLES);
        var inventory = action.inventory();
        var unitId = UserUnits.chosen(inventory == null ? null : inventory.unitId(), this.context,
                StockStructs.Error.UNIT_NOT_YOURS);
        var adjusted = 0;
        var counts = inventory.counts() == null ? List.<Count>of() : inventory.counts();
        // the levels of every product counted, in one query; each line then checked in its order
        var stock = new AuxStockMovement(this.context);
        var known = stock.levelsAt(unitId, counts.stream()
                .filter(count -> count != null && count.productId() != null)
                .map(Count::productId)
                .toList());
        for (var count : counts) {
            if (count == null || count.productId() == null || count.quantity() == null || count.quantity() < 0
                    || count.quantity() > 10 * AuxStockMovement.MAX_QUANTITY) {
                throw new ApiException(StockStructs.Error.INVALID_QUANTITY);
            }
            var level = known.get(count.productId());
            if (level == null) {
                throw new ApiException(StockStructs.Error.NO_STOCK, Map.of("id", String.valueOf(count.productId())));
            }
            if (level.quantity()
                    .equals(count.quantity())) {
                continue;
            }
            var quantity = stock.move(level, count.productId(), unitId, StockMovementKind.ADJUSTMENT, count.quantity()
                    - level.quantity());
            // the level in hand follows: the same product counted again compares with what it is now
            level.withQuantity(quantity);
            adjusted++;
        }
        return new Adjusted(adjusted);
    }
}
