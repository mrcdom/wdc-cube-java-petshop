package br.com.wdc.petshop.api.impl.stock;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.petshop.domain.PetshopAmbient;
import br.com.wdc.petshop.domain.product.Product;
import br.com.wdc.petshop.domain.stocklevel.StockLevel;
import br.com.wdc.petshop.domain.stocklevel.StockLevelKey;
import br.com.wdc.petshop.domain.stocklevel.StockLevelRepository;
import br.com.wdc.petshop.domain.stockmovement.StockMovement;
import br.com.wdc.petshop.domain.stockmovement.StockMovementKind;
import br.com.wdc.petshop.domain.stockmovement.StockMovementRepository;
import br.com.wdc.petshop.domain.unit.Unit;
import br.com.wdc.petshop.domain.user.User;

/**
 * A movement of a product's stock at a unit: the movement recorded, by the caller, now, and the level changed. A
 * product the unit never stocked gets its level, with no minimum.
 */
public final class StockMoves {

    private StockMoves() {
    }

    /** Moves {@code delta} (positive in, negative out) of the product's stock at the unit; the level's new quantity. */
    public static int move(long productId, long unitId, StockMovementKind kind, int delta, ApiContext context,
            PetshopAmbient ambient) {
        var levels = StockLevelRepository.BEAN.get()
                .with(ambient);
        var level = levels.fetchById(new StockLevelKey(productId, unitId), null);
        var now = LocalDateTime.now(context.clock())
                .truncatedTo(ChronoUnit.SECONDS);
        StockMovementRepository.BEAN.get()
                .with(ambient)
                .insert(new StockMovement().withProduct(new Product().withId(productId))
                        .withUnit(new Unit().withId(unitId))
                        .withKind(kind)
                        .withQuantity(delta)
                        .withAt(now)
                        .withUser(new User().withId(context.requireUser()
                                .userId())));
        if (level == null) {
            var quantity = Math.max(0, delta);
            levels.insert(new StockLevel().withProduct(new Product().withId(productId))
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
        levels.update(changed, level, new StockLevel().withQuantity(0));
        return quantity;
    }
}
