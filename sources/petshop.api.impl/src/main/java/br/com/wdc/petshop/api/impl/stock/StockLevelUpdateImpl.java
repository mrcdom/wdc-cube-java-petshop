package br.com.wdc.petshop.api.impl.stock;

import static br.com.wdc.framework.domain.projection.ProjectionValues.PV;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.impl.UserUnits;
import br.com.wdc.petshop.api.stock.StockLevelUpdate.LevelChanges;
import br.com.wdc.petshop.api.stock.StockLevelUpdate;
import br.com.wdc.petshop.api.stock.StockStructs;
import br.com.wdc.petshop.api.stock.StockStructs.LevelRow;
import br.com.wdc.petshop.domain.stocklevel.StockLevel;
import br.com.wdc.petshop.domain.stocklevel.StockLevelKey;

/** Changes a product's level at one of the caller's units: its minimum, batch and expiry. */
public final class StockLevelUpdateImpl implements ApiCall<StockLevelUpdate, LevelRow> {

    private final ApiContext context;

    private final Repos repos;

    StockLevelUpdateImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public LevelRow run(StockLevelUpdate action) {
        this.context.requireRole(StockLevelUpdate.ROLES);
        var unitId = UserUnits.chosen(action.unitId(), this.context, StockStructs.Error.UNIT_NOT_YOURS);
        var levels = this.repos.stockLevels();
        var key = new StockLevelKey(action.productId(), unitId);
        var level = action.productId() == null ? null : levels.fetchById(key, null);
        if (level == null) {
            throw new ApiException(StockStructs.Error.LEVEL_NOT_FOUND);
        }
        levels.update(changedOf(level, action.changes()), level, new StockLevel()
                .withMinimum(PV.i32)
                .withBatch(PV.str)
                .withExpires(LocalDate.MIN));
        return AuxStockRows.levelOf(levels.fetchById(key, null), action.productId(), unitId);
    }

    /** The level as changed: a minimum in range, a batch of up to 20 letters, an expiry that is a day or none. */
    private static StockLevel changedOf(StockLevel level, LevelChanges changes) {
        var minimum = changes == null ? null : changes.minimum();
        var batch = changes == null || changes.batch() == null ? ""
                : changes.batch()
                        .strip();
        if (minimum == null || minimum < 0 || minimum > 10 * AuxStockMovement.MAX_QUANTITY || batch
                .length() > 20) {
            throw new ApiException(StockStructs.Error.INVALID_LEVEL);
        }
        LocalDate expires = null;
        if (changes.expires() != null && !changes.expires()
                .isEmpty()) {
            try {
                expires = LocalDate.parse(changes.expires());
            } catch (DateTimeParseException _) {
                throw new ApiException(StockStructs.Error.INVALID_LEVEL);
            }
        }
        return new StockLevel()
                .withProduct(level.product())
                .withUnit(level.unit())
                .withMinimum(minimum)
                .withBatch(batch)
                .withExpires(expires);
    }
}
