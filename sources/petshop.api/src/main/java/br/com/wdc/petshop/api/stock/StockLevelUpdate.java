package br.com.wdc.petshop.api.stock;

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
import br.com.wdc.framework.api.Codecs;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.framework.api.JsonCodec;
import br.com.wdc.framework.api.ParamType;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectInput;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectOutput;
import br.com.wdc.petshop.api.stock.StockStructs.LevelRow;
import br.com.wdc.petshop.api.user.UserStructs.Profile;
import io.swagger.v3.oas.annotations.media.Schema;

/** Changes a product's level at a unit (profile MANAGER): its minimum, batch and expiry. */
public final class StockLevelUpdate implements ApiAction<StockLevelUpdate.Outcome> {

    /** Who may carry it out. */
    public static final Set<String> ROLES = Profile.roles(StockStructs.MANAGERS);

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final Long productId;

    private final Long unitId;

    private final LevelChanges changes;

    public StockLevelUpdate() {
        this(null, null, null);
    }

    private StockLevelUpdate(Long productId, Long unitId, LevelChanges changes) {
        this.productId = productId;
        this.unitId = unitId;
        this.changes = changes;
    }

    /** The product. */
    public StockLevelUpdate withProductId(Long productId) {
        return new StockLevelUpdate(productId, unitId, changes);
    }

    public Long productId() {
        return productId;
    }

    /** The unit: one of the user's. */
    public StockLevelUpdate withUnitId(Long unitId) {
        return new StockLevelUpdate(productId, unitId, changes);
    }

    public Long unitId() {
        return unitId;
    }

    /** The changes. */
    public StockLevelUpdate withChanges(LevelChanges changes) {
        return new StockLevelUpdate(productId, unitId, changes);
    }

    public LevelChanges changes() {
        return changes;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param level the level as it now stands
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(LevelRow level, ApiTiming timing) {
    }

    /**
     * What a level's change writes: every field
     *
     * @param minimum its minimum, 0 or more
     * @param batch its batch, up to 20 letters; empty for none
     * @param expires when it expires, YYYY-MM-DD; null for never
     */
    @Schema(description = "What a level's change writes: every field")
    public record LevelChanges(
            @Schema(description = "Its minimum, 0 or more") Integer minimum,
            @Schema(description = "Its batch, up to 20 letters; empty for none") String batch,
            @Schema(description = "When it expires, YYYY-MM-DD; null for never") String expires) {

        public static final JsonCodec<LevelChanges> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, LevelChanges value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("minimum");
                Codecs.INT.write(out, value.minimum);
                out.name("batch");
                Codecs.STRING.write(out, value.batch);
                out.name("expires");
                Codecs.STRING.write(out, value.expires);
                out.endObject();
            }

            @Override
            public LevelChanges read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                Integer minimum = null;
                String batch = null;
                String expires = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "minimum" -> minimum = Codecs.INT.read(in);
                    case "batch" -> batch = Codecs.STRING.read(in);
                    case "expires" -> expires = Codecs.STRING.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new LevelChanges(minimum, batch, expires);
            }
        };
    }

    /** {@code PUT /stock/{productId}/{unitId}}. */
    public static final class Contract extends ActionContract<StockLevelUpdate, LevelRow, Outcome> {

        private final ActionParam<Long> productId = path("productId", ParamType.LONG, "The product");
        private final ActionParam<Long> unitId = path("unitId", ParamType.LONG, "The unit: one of the user's");
        private final ActionBody<LevelChanges> changes = body(LevelChanges.CODEC, LevelChanges.class, "The changes");

        private Contract() {
            super(HttpMethod.PUT, "/stock/{productId}/{unitId}", "stock",
                    "Changes a product's level (profile MANAGER)",
                    ActionAnswer.of(LevelRow.CODEC, LevelRow.class),
                    Api.Error.FORBIDDEN,
                    StockStructs.Error.UNIT_NOT_YOURS,
                    StockStructs.Error.LEVEL_NOT_FOUND,
                    StockStructs.Error.INVALID_LEVEL);
        }

        @Override
        protected void write(ActionRequest request, StockLevelUpdate action) {
            request.set(this.productId, action.productId());
            request.set(this.unitId, action.unitId());
            request.setBody(this.changes, action.changes());
        }

        @Override
        protected StockLevelUpdate read(ActionRequest request) {
            return new StockLevelUpdate()
                    .withProductId(request.get(this.productId))
                    .withUnitId(request.get(this.unitId))
                    .withChanges(request.body(this.changes));
        }

        @Override
        protected Outcome outcome(ApiReply<LevelRow> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
