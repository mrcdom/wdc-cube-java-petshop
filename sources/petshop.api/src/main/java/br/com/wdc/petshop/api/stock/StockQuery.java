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
import br.com.wdc.petshop.api.stock.StockStructs.StockRow;

/**
 * A unit's stock, a row per product, by name; its alerts alone (out of it, or under the minimum),
         or a category's and its
 * descendants', when asked.
 */
public final class StockQuery implements ApiAction<StockQuery.Outcome> {

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    /**
     * What it answers.
     *
     * @param rows the rows
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(List<StockRow> rows, ApiTiming timing) {
    }

    private final Long unitId;

    private final Boolean alert;

    private final Long categoryId;

    public StockQuery() {
        this(null, null, null);
    }

    private StockQuery(Long unitId, Boolean alert, Long categoryId) {
        this.unitId = unitId;
        this.alert = alert;
        this.categoryId = categoryId;
    }

    /** The unit: one of the user's; their first when absent. */
    public StockQuery withUnitId(Long unitId) {
        return new StockQuery(unitId, alert, categoryId);
    }

    /** Only the alerts. */
    public StockQuery withAlert(Boolean alert) {
        return new StockQuery(unitId, alert, categoryId);
    }

    /** Only the category's and its descendants'. */
    public StockQuery withCategoryId(Long categoryId) {
        return new StockQuery(unitId, alert, categoryId);
    }

    public Long unitId() {
        return unitId;
    }

    public Boolean alert() {
        return alert;
    }

    public Long categoryId() {
        return categoryId;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /** {@code GET /stock}. */
    public static final class Contract extends ActionContract<StockQuery, List<StockRow>, Outcome> {

        private final ActionParam<Long> unitId = query("unit", ParamType.LONG,
                "The unit: one of the user's; their first when absent").atLeast(1);
        private final ActionParam<Boolean> alert = query("alert", ParamType.BOOLEAN, "Only the alerts");
        private final ActionParam<Long> categoryId = query("category", ParamType.LONG,
                "Only the category's and its descendants'").atLeast(1);

        private Contract() {
            super(HttpMethod.GET, "/stock", "stock",
                    "A unit's stock",
                    ActionAnswer.listOf(StockRow.CODEC, StockRow.class),
                    StockStructs.Error.UNIT_NOT_YOURS);
        }

        @Override
        protected void write(ActionRequest request, StockQuery action) {
            request.set(this.unitId, action.unitId());
            request.set(this.alert, action.alert());
            request.set(this.categoryId, action.categoryId());
        }

        @Override
        protected StockQuery read(ActionRequest request) {
            return new StockQuery()
                    .withUnitId(request.get(this.unitId))
                    .withAlert(request.get(this.alert))
                    .withCategoryId(request.get(this.categoryId));
        }

        @Override
        protected Outcome outcome(ApiReply<List<StockRow>> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
