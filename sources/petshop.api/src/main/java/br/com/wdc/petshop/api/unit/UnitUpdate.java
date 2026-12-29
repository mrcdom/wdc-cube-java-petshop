package br.com.wdc.petshop.api.unit;

import java.util.Set;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionBody;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionParam;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.Api;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.framework.api.ParamType;
import br.com.wdc.petshop.api.unit.UnitStructs.UnitDetail;
import br.com.wdc.petshop.api.unit.UnitStructs.UnitFields;
import br.com.wdc.petshop.api.user.UserStructs.Profile;

/** Saves one of the user's units (profile MANAGER): its name, goal, hours and holidays. */
public final class UnitUpdate implements ApiAction<UnitUpdate.Outcome> {

    /** Who may carry it out. */
    public static final Set<String> ROLES = Profile.roles(UnitStructs.WRITERS);

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final Long unitId;

    private final UnitFields fields;

    public UnitUpdate() {
        this(null, null);
    }

    private UnitUpdate(Long unitId, UnitFields fields) {
        this.unitId = unitId;
        this.fields = fields;
    }

    /** The unit. */
    public UnitUpdate withUnitId(Long unitId) {
        return new UnitUpdate(unitId, fields);
    }

    public Long unitId() {
        return unitId;
    }

    /** What the save writes. */
    public UnitUpdate withFields(UnitFields fields) {
        return new UnitUpdate(unitId, fields);
    }

    public UnitFields fields() {
        return fields;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param unit   the unit as it now stands
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(UnitDetail unit, ApiTiming timing) {
    }

    /** {@code PUT /units/{unitId}}. */
    public static final class Contract extends ActionContract<UnitUpdate, UnitDetail, Outcome> {

        private final ActionParam<Long> unitId = path("unitId", ParamType.LONG, "The unit");
        private final ActionBody<UnitFields> fields = body(UnitFields.CODEC, UnitFields.class, "What the save writes");

        private Contract() {
            super(HttpMethod.PUT, "/units/{unitId}", "unit",
                    "Saves a unit (profile MANAGER)",
                    ActionAnswer.of(UnitDetail.CODEC, UnitDetail.class),
                    Api.Error.FORBIDDEN,
                    UnitStructs.Error.UNIT_NOT_FOUND,
                    UnitStructs.Error.UNIT_NOT_YOURS,
                    UnitStructs.Error.INVALID_NAME,
                    UnitStructs.Error.INVALID_GOAL,
                    UnitStructs.Error.INVALID_HOURS,
                    UnitStructs.Error.INVALID_HOLIDAY);
        }

        @Override
        protected void write(ActionRequest request, UnitUpdate action) {
            request.set(this.unitId, action.unitId());
            request.setBody(this.fields, action.fields());
        }

        @Override
        protected UnitUpdate read(ActionRequest request) {
            return new UnitUpdate()
                    .withUnitId(request.get(this.unitId))
                    .withFields(request.body(this.fields));
        }

        @Override
        protected Outcome outcome(ApiReply<UnitDetail> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
