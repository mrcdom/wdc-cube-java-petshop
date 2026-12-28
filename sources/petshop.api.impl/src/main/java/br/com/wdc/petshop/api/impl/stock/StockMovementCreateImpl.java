package br.com.wdc.petshop.api.impl.stock;

import java.util.Map;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.framework.domain.exception.InvalidRequestException;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.stock.StockMovementCreate;
import br.com.wdc.petshop.api.stock.StockStructs;
import br.com.wdc.petshop.api.stock.StockStructs.LevelRow;
import br.com.wdc.petshop.domain.PetshopAmbient;
import br.com.wdc.petshop.domain.product.Product;
import br.com.wdc.petshop.domain.product.ProductRepository;
import br.com.wdc.petshop.domain.stocklevel.StockLevelKey;
import br.com.wdc.petshop.domain.stocklevel.StockLevelRepository;
import br.com.wdc.petshop.domain.stockmovement.StockMovementKind;

/**
 * Moves a product's stock at one of the caller's units: in, out, or an adjustment by the difference (negative takes
 * out). The product has a level at the unit, and the stock never goes below zero.
 */
public final class StockMovementCreateImpl implements ApiImpl<StockMovementCreate, LevelRow> {

    /** The largest quantity a movement moves. */
    static final int MAX_QUANTITY = 100_000;

    @Override
    public LevelRow run(StockMovementCreate action, ApiContext context) {
        context.requireRole(StockMovementCreate.ROLES);
        var fields = action.movement();
        if (fields == null) {
            throw new InvalidRequestException("movement: the unit, the product, the kind and the quantity");
        }
        var unitId = StockRows.unitOf(fields.unitId(), context);
        var ambient = PetshopAmbients.of(context);
        StockMovementKind kind;
        try {
            kind = StockMovementKind.valueOf(fields.kind());
        } catch (IllegalArgumentException | NullPointerException wrong) {
            throw new InvalidRequestException("kind: IN, OUT or ADJUSTMENT");
        }
        var quantity = fields.quantity();
        if (quantity != null && quantity == 0) {
            throw new ApiException(StockStructs.Error.QUANTITY_ZERO);
        }
        var least = kind == StockMovementKind.ADJUSTMENT ? -MAX_QUANTITY : 1;
        if (quantity == null || quantity < least || quantity > MAX_QUANTITY) {
            throw new ApiException(StockStructs.Error.INVALID_QUANTITY);
        }
        return move(fields.productId(), unitId, kind, kind == StockMovementKind.OUT ? -quantity : quantity, context,
                ambient);
    }

    /** Moves {@code delta} of the product's stock at the unit: its level exists, and never goes below zero. */
    static LevelRow move(Long productId, long unitId, StockMovementKind kind, int delta, ApiContext context,
            PetshopAmbient ambient) {
        var product = productId == null ? null
                : ProductRepository.BEAN.get()
                        .with(ambient)
                        .fetchById(productId, new Product().withId(ProjectionValues.INSTANCE.i64));
        if (product == null) {
            throw new ApiException(StockStructs.Error.PRODUCT_NOT_FOUND);
        }
        var levels = StockLevelRepository.BEAN.get()
                .with(ambient);
        var key = new StockLevelKey(productId, unitId);
        var level = levels.fetchById(key, null);
        if (level == null) {
            throw new ApiException(StockStructs.Error.LEVEL_NOT_FOUND);
        }
        if (level.quantity() + delta < 0) {
            throw new ApiException(StockStructs.Error.SHORT, Map.of("quantity", String.valueOf(level.quantity())));
        }
        StockMoves.move(productId, unitId, kind, delta, context, ambient);
        return StockRows.levelOf(levels.fetchById(key, null), productId, unitId);
    }
}
