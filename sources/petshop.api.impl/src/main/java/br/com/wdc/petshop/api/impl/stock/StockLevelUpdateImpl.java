package br.com.wdc.petshop.api.impl.stock;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.impl.UserUnits;
import br.com.wdc.petshop.api.stock.StockLevelUpdate;
import br.com.wdc.petshop.api.stock.StockStructs;
import br.com.wdc.petshop.api.stock.StockStructs.LevelRow;
import br.com.wdc.petshop.domain.stocklevel.StockLevel;
import br.com.wdc.petshop.domain.stocklevel.StockLevelKey;
import br.com.wdc.petshop.domain.stocklevel.StockLevelRepository;

/** Changes a product's level at one of the caller's units: its minimum, batch and expiry. */
public final class StockLevelUpdateImpl implements ApiImpl<StockLevelUpdate, LevelRow> {

    @Override
    public LevelRow run(StockLevelUpdate action, ApiContext context) {
        context.requireRole(StockLevelUpdate.ROLES);
        var unitId = UserUnits.chosen(action.unitId(), context, StockStructs.Error.UNIT_NOT_YOURS);
        var levels = StockLevelRepository.BEAN.get()
                .with(PetshopAmbients.of(context));
        var key = new StockLevelKey(action.productId(), unitId);
        var level = action.productId() == null ? null : levels.fetchById(key, null);
        if (level == null) {
            throw new ApiException(StockStructs.Error.LEVEL_NOT_FOUND);
        }
        var changes = action.changes();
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
            } catch (DateTimeParseException wrong) {
                throw new ApiException(StockStructs.Error.INVALID_LEVEL);
            }
        }
        var pv = ProjectionValues.INSTANCE;
        levels.update(new StockLevel().withProduct(level.product())
                .withUnit(level.unit())
                .withMinimum(minimum)
                .withBatch(batch)
                .withExpires(expires), level,
                new StockLevel().withMinimum(pv.i32)
                        .withBatch(pv.str)
                        .withExpires(LocalDate.MIN));
        return AuxStockRows.levelOf(levels.fetchById(key, null), action.productId(), unitId);
    }
}
