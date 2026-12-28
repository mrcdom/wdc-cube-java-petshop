package br.com.wdc.petshop.api.stock;

import java.util.Set;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionBody;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.Api;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.Codecs;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.framework.api.JsonCodec;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectInput;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectOutput;
import br.com.wdc.petshop.api.stock.StockStructs.LevelRow;
import br.com.wdc.petshop.api.stock.StockStructs.StockMovementKind;
import br.com.wdc.petshop.api.user.UserStructs.Profile;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Moves a product's stock at a unit (profiles MANAGER, RECEPTIONIST or CASHIER): in, out, or an adjustment by
 * the difference; never below zero.
 */
public final class StockMovementCreate implements ApiAction<StockMovementCreate.Outcome> {

    /** Who may carry it out. */
    public static final Set<String> ROLES = Profile.roles(StockStructs.MOVERS);

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final NewMovement movement;

    public StockMovementCreate() {
        this(null);
    }

    private StockMovementCreate(NewMovement movement) {
        this.movement = movement;
    }

    /** The movement. */
    public StockMovementCreate withMovement(NewMovement movement) {
        return new StockMovementCreate(movement);
    }

    public NewMovement movement() {
        return movement;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param level the stock as it now stands
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(LevelRow level, ApiTiming timing) {
    }

    /**
     * What a movement writes
     *
     * @param unitId the unit: one of the user's
     * @param productId the product
     * @param kind how it changes the stock
     * @param quantity how many, 1 to 100,000; an adjustment's, -100,000 to 100,000, not 0
     */
    @Schema(description = "What a movement writes")
    public record NewMovement(
            @Schema(description = "The unit: one of the user's") Long unitId,
            @Schema(description = "The product") Long productId,
            @Schema(description = "How it changes the stock") StockMovementKind kind,
            @Schema(description = "How many, 1 to 100,000; an adjustment's, -100,000 to 100,000, not 0")
                    Integer quantity) {

        public static final JsonCodec<NewMovement> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, NewMovement value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("unitId");
                Codecs.LONG.write(out, value.unitId);
                out.name("productId");
                Codecs.LONG.write(out, value.productId);
                out.name("kind");
                StockMovementKind.CODEC.write(out, value.kind);
                out.name("quantity");
                Codecs.INT.write(out, value.quantity);
                out.endObject();
            }

            @Override
            public NewMovement read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                Long unitId = null;
                Long productId = null;
                StockMovementKind kind = null;
                Integer quantity = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "unitId" -> unitId = Codecs.LONG.read(in);
                    case "productId" -> productId = Codecs.LONG.read(in);
                    case "kind" -> kind = StockMovementKind.CODEC.read(in);
                    case "quantity" -> quantity = Codecs.INT.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new NewMovement(unitId, productId, kind, quantity);
            }
        };
    }

    /** {@code POST /stock/movements}. */
    public static final class Contract extends ActionContract<StockMovementCreate, LevelRow, Outcome> {

        private final ActionBody<NewMovement> movement = body(NewMovement.CODEC, NewMovement.class, "The movement");

        private Contract() {
            super(HttpMethod.POST, "/stock/movements", "stock",
                    "Moves a product's stock (profiles MANAGER, RECEPTIONIST or CASHIER)",
                    ActionAnswer.of(LevelRow.CODEC, LevelRow.class),
                    Api.Error.FORBIDDEN,
                    StockStructs.Error.UNIT_NOT_YOURS,
                    StockStructs.Error.PRODUCT_NOT_FOUND,
                    StockStructs.Error.LEVEL_NOT_FOUND,
                    StockStructs.Error.SHORT,
                    StockStructs.Error.QUANTITY_ZERO,
                    StockStructs.Error.INVALID_QUANTITY);
        }

        @Override
        protected void write(ActionRequest request, StockMovementCreate action) {
            request.setBody(this.movement, action.movement());
        }

        @Override
        protected StockMovementCreate read(ActionRequest request) {
            return new StockMovementCreate()
                    .withMovement(request.body(this.movement));
        }

        @Override
        protected Outcome outcome(ApiReply<LevelRow> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
