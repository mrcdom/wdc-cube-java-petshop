package br.com.wdc.petshop.api.impl.stock;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.impl.Blocks;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.stock.StockStructs;
import br.com.wdc.petshop.api.stock.StockStructs.LevelRow;
import br.com.wdc.petshop.domain.product.Product;
import br.com.wdc.petshop.domain.product.ProductRepository;
import br.com.wdc.petshop.domain.stocklevel.StockLevel;
import br.com.wdc.petshop.domain.stocklevel.StockLevelCriteria;
import br.com.wdc.petshop.domain.stocklevel.StockLevelKey;
import br.com.wdc.petshop.domain.stocklevel.StockLevelRepository;
import br.com.wdc.petshop.domain.stockmovement.StockMovement;
import br.com.wdc.petshop.domain.stockmovement.StockMovementKind;
import br.com.wdc.petshop.domain.stockmovement.StockMovementRepository;
import br.com.wdc.petshop.domain.unit.Unit;
import br.com.wdc.petshop.domain.user.User;

/**
 * A movement of a product's stock at a unit: the movement recorded, by the caller, now, and the level changed. A
 * product the unit never stocked gets its level, with no minimum. Shared on purpose: a sale paid or cancelled and a
 * purchase order received move the stock by it.
 */
public final class AuxStockMovement {

    /** The most a movement moves. */
    static final int MAX_QUANTITY = 100_000;

    private final ApiContext context;

    private final StockLevelRepository levels;

    private final StockMovementRepository movements;

    private final ProductRepository products;

    public AuxStockMovement(ApiContext context) {
        var ambient = PetshopAmbients.of(context);
        this.context = context;
        this.levels = StockLevelRepository.BEAN.get()
                .with(ambient);
        this.movements = StockMovementRepository.BEAN.get()
                .with(ambient);
        this.products = ProductRepository.BEAN.get()
                .with(ambient);
    }

    /** The unit's levels of the products, by product, in one query: a product the unit does not stock is not there. */
    public Map<Long, StockLevel> levelsAt(long unitId, Collection<Long> productIds) {
        var found = new HashMap<Long, StockLevel>();
        Blocks.ofKeys(new ArrayList<>(new LinkedHashSet<>(productIds)), block -> this.levels.fetch(
                new StockLevelCriteria().withUnitId(unitId)
                        .productId()
                        .in(block)
                        .withProjection(this.levels.newProjection())))
                .forEach(level -> found.put(level.product()
                        .id(), level));
        return found;
    }

    /** Moves {@code delta} (positive in, negative out) of the product's stock at the unit; the level's new quantity. */
    public int move(long productId, long unitId, StockMovementKind kind, int delta) {
        return move(this.levels.fetchById(new StockLevelKey(productId, unitId), null), productId, unitId, kind, delta);
    }

    /**
     * Moves {@code delta} of the product's stock at the unit, from {@code level}, the unit's level of the product the
     * caller read ({@code null} when it stocks none); the level's new quantity.
     */
    public int move(StockLevel level, long productId, long unitId, StockMovementKind kind, int delta) {
        var now = LocalDateTime.now(this.context.clock())
                .truncatedTo(ChronoUnit.SECONDS);
        this.movements.insert(new StockMovement().withProduct(new Product().withId(productId))
                .withUnit(new Unit().withId(unitId))
                .withKind(kind)
                .withQuantity(delta)
                .withAt(now)
                .withUser(new User().withId(this.context.requireUser()
                        .userId())));
        if (level == null) {
            var quantity = Math.max(0, delta);
            this.levels.insert(new StockLevel().withProduct(new Product().withId(productId))
                    .withUnit(new Unit().withId(unitId))
                    .withQuantity(quantity)
                    .withMinimum(0)
                    .withBatch(""));
            return quantity;
        }
        var quantity = level.quantity() + delta;
        var changed = new StockLevel().withProduct(level.product())
                .withUnit(level.unit())
                .withQuantity(quantity);
        this.levels.update(changed, level, new StockLevel().withQuantity(0));
        return quantity;
    }

    /** Moves {@code delta} of the product's stock at the unit: its level exists, and never goes below zero. */
    LevelRow checkedMove(Long productId, long unitId, StockMovementKind kind, int delta) {
        var product = productId == null ? null
                : this.products.fetchById(productId, new Product().withId(ProjectionValues.INSTANCE.i64));
        if (product == null) {
            throw new ApiException(StockStructs.Error.PRODUCT_NOT_FOUND);
        }
        var key = new StockLevelKey(productId, unitId);
        var level = this.levels.fetchById(key, null);
        if (level == null) {
            throw new ApiException(StockStructs.Error.LEVEL_NOT_FOUND);
        }
        if (level.quantity() + delta < 0) {
            throw new ApiException(StockStructs.Error.SHORT, Map.of("quantity", String.valueOf(level.quantity())));
        }
        move(productId, unitId, kind, delta);
        return AuxStockRows.levelOf(this.levels.fetchById(key, null), productId, unitId);
    }
}
