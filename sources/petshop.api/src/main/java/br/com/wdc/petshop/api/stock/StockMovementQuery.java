package br.com.wdc.petshop.api.stock;

import java.util.List;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionParam;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.framework.api.ParamType;
import br.com.wdc.petshop.api.stock.StockStructs.MovementRow;

/** A unit's last 200 movements, the most recent first; a product's, when asked. */
public final class StockMovementQuery implements ApiAction<StockMovementQuery.Outcome> {

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final Long unitId;

    private final Long productId;

    public StockMovementQuery() {
        this(null, null);
    }

    private StockMovementQuery(Long unitId, Long productId) {
        this.unitId = unitId;
        this.productId = productId;
    }

    /** The unit: one of the user's; their first when absent. */
    public StockMovementQuery withUnitId(Long unitId) {
        return new StockMovementQuery(unitId, productId);
    }

    public Long unitId() {
        return unitId;
    }

    /** Only the product's. */
    public StockMovementQuery withProductId(Long productId) {
        return new StockMovementQuery(unitId, productId);
    }

    public Long productId() {
        return productId;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param movements the movements
     * @param timing    how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(List<MovementRow> movements, ApiTiming timing) {
    }

    /** {@code GET /stock/movements}. */
    public static final class Contract extends ActionContract<StockMovementQuery, List<MovementRow>, Outcome> {

        private final ActionParam<Long> unitId = query("unit", ParamType.LONG,
                "The unit: one of the user's; their first when absent").atLeast(1);
        private final ActionParam<Long> productId = query("product", ParamType.LONG, "Only the product's").atLeast(1);

        private Contract() {
            super(HttpMethod.GET, "/stock/movements", "stock",
                    "A unit's movements",
                    ActionAnswer.listOf(MovementRow.CODEC, MovementRow.class),
                    StockStructs.Error.UNIT_NOT_YOURS);
        }

        @Override
        protected void write(ActionRequest request, StockMovementQuery action) {
            request.set(this.unitId, action.unitId());
            request.set(this.productId, action.productId());
        }

        @Override
        protected StockMovementQuery read(ActionRequest request) {
            return new StockMovementQuery()
                    .withUnitId(request.get(this.unitId))
                    .withProductId(request.get(this.productId));
        }

        @Override
        protected Outcome outcome(ApiReply<List<MovementRow>> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
