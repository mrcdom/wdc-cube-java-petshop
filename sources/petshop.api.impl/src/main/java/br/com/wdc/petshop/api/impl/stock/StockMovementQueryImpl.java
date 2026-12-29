package br.com.wdc.petshop.api.impl.stock;

import java.util.List;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.impl.UserUnits;
import br.com.wdc.petshop.api.stock.StockMovementQuery;
import br.com.wdc.petshop.api.stock.StockStructs;
import br.com.wdc.petshop.api.stock.StockStructs.MovementRow;
import br.com.wdc.petshop.domain.stockmovement.StockMovementCriteria;

/** A unit's last movements, the most recent first; a product's, when asked. */
public final class StockMovementQueryImpl implements ApiCall<StockMovementQuery, List<MovementRow>> {

    /** How many movements it brings. */
    static final int MOST = 200;

    private final ApiContext context;

    private final Repos repos;

    StockMovementQueryImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public List<MovementRow> run(StockMovementQuery action) {
        this.context.requireUser();
        var unitId = UserUnits.chosen(action.unitId(), this.context, StockStructs.Error.UNIT_NOT_YOURS);
        var movements = this.repos.stockMovements();
        return movements.fetch(new StockMovementCriteria()
                .withUnitId(unitId)
                .withProductId(action.productId())
                .withOrderBy(StockMovementCriteria.OrderBy.MOST_RECENT_FIRST)
                .withProjection(movements.newProjection()), 0, MOST)
                .stream()
                .map(AuxStockRows::movementOf)
                .toList();
    }
}
