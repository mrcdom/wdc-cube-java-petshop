package br.com.wdc.petshop.api.impl.stock;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.framework.domain.exception.InvalidRequestException;
import br.com.wdc.petshop.api.impl.Codes;
import br.com.wdc.petshop.api.impl.UserUnits;
import br.com.wdc.petshop.api.stock.StockMovementCreate;
import br.com.wdc.petshop.api.stock.StockStructs.LevelRow;
import br.com.wdc.petshop.api.stock.StockStructs;
import br.com.wdc.petshop.domain.stockmovement.StockMovementKind;

/**
 * Moves a product's stock at one of the caller's units: in, out, or an adjustment by the difference (negative takes
 * out). The product has a level at the unit, and the stock never goes below zero.
 */
public final class StockMovementCreateImpl implements ApiCall<StockMovementCreate, LevelRow> {

    private final ApiContext context;

    StockMovementCreateImpl(ApiContext context) {
        this.context = context;
    }

    @Override
    public LevelRow run(StockMovementCreate action) {
        this.context.requireRole(StockMovementCreate.ROLES);
        var fields = action.movement();
        if (fields == null) {
            throw new InvalidRequestException("movement: the unit, the product, the kind and the quantity");
        }
        var unitId = UserUnits.chosen(fields.unitId(), this.context, StockStructs.Error.UNIT_NOT_YOURS);
        var kind = Codes.as(StockMovementKind.class, fields.kind());
        if (kind == null) {
            throw new InvalidRequestException("kind: IN, OUT or ADJUSTMENT");
        }
        var quantity = fields.quantity();
        if (quantity != null && quantity == 0) {
            throw new ApiException(StockStructs.Error.QUANTITY_ZERO);
        }
        var least = kind == StockMovementKind.ADJUSTMENT ? -AuxStockMovement.MAX_QUANTITY : 1;
        if (quantity == null || quantity < least || quantity > AuxStockMovement.MAX_QUANTITY) {
            throw new ApiException(StockStructs.Error.INVALID_QUANTITY);
        }
        return new AuxStockMovement(this.context).checkedMove(fields.productId(), unitId, kind,
                kind == StockMovementKind.OUT ? -quantity : quantity);
    }

}
