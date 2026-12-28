package br.com.wdc.petshop.api.unit;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionParam;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.framework.api.ParamType;
import br.com.wdc.petshop.api.unit.UnitStructs.UnitDetail;

/** One of the user's units, with its hours and holidays. */
public final class UnitGet implements ApiAction<UnitGet.Outcome> {

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    /**
     * What it answers.
     *
     * @param unit the unit
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(UnitDetail unit, ApiTiming timing) {
    }

    private final Long unitId;

    public UnitGet() {
        this(null);
    }

    private UnitGet(Long unitId) {
        this.unitId = unitId;
    }

    /** The unit. */
    public UnitGet withUnitId(Long unitId) {
        return new UnitGet(unitId);
    }

    public Long unitId() {
        return unitId;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /** {@code GET /units/{unitId}}. */
    public static final class Contract extends ActionContract<UnitGet, UnitDetail, Outcome> {

        private final ActionParam<Long> unitId = path("unitId", ParamType.LONG, "The unit");

        private Contract() {
            super(HttpMethod.GET, "/units/{unitId}", "unit",
                    "A unit",
                    ActionAnswer.of(UnitDetail.CODEC, UnitDetail.class),
                    UnitStructs.Error.UNIT_NOT_FOUND,
                    UnitStructs.Error.UNIT_NOT_YOURS);
        }

        @Override
        protected void write(ActionRequest request, UnitGet action) {
            request.set(this.unitId, action.unitId());
        }

        @Override
        protected UnitGet read(ActionRequest request) {
            return new UnitGet()
                    .withUnitId(request.get(this.unitId));
        }

        @Override
        protected Outcome outcome(ApiReply<UnitDetail> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
