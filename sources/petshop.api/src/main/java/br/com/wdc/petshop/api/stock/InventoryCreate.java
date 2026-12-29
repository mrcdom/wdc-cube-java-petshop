package br.com.wdc.petshop.api.stock;

import java.util.List;
import java.util.Set;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionBody;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.Api;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.framework.api.JsonCodec;
import br.com.wdc.framework.api.JsonRecord;
import br.com.wdc.petshop.api.user.UserStructs.Profile;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Applies an inventory count at a unit (profile MANAGER): each product counted whose stock differs is adjusted to the
 * count.
 */
public final class InventoryCreate implements ApiAction<InventoryCreate.Outcome> {

    /** Who may carry it out. */
    public static final Set<String> ROLES = Profile.roles(StockStructs.MANAGERS);

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final Inventory inventory;

    public InventoryCreate() {
        this(null);
    }

    private InventoryCreate(Inventory inventory) {
        this.inventory = inventory;
    }

    /** The count. */
    public InventoryCreate withInventory(Inventory inventory) {
        return new InventoryCreate(inventory);
    }

    public Inventory inventory() {
        return inventory;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param result how many it adjusted
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(Adjusted result, ApiTiming timing) {
    }

    /**
     * An inventory count of a unit
     *
     * @param unitId the unit: one of the user's
     * @param counts the products counted
     */
    @Schema(description = "An inventory count of a unit")
    @JsonRecord
    public record Inventory(
            @Schema(description = "The unit: one of the user's") Long unitId,
            @Schema(description = "The products counted") List<Count> counts) {

        public static final JsonCodec<Inventory> CODEC = InventoryCreateInventoryCodec.INSTANCE;
    }

    /**
     * A product counted
     *
     * @param productId the product
     * @param quantity how many were counted, 0 or more
     */
    @Schema(description = "A product counted")
    @JsonRecord
    public record Count(
            @Schema(description = "The product") Long productId,
            @Schema(description = "How many were counted, 0 or more") Integer quantity) {

        public static final JsonCodec<Count> CODEC = InventoryCreateCountCodec.INSTANCE;
    }

    /**
     * What an inventory count adjusted
     *
     * @param adjusted how many products it adjusted
     */
    @Schema(description = "What an inventory count adjusted")
    @JsonRecord
    public record Adjusted(
            @Schema(description = "How many products it adjusted") Integer adjusted) {

        public static final JsonCodec<Adjusted> CODEC = InventoryCreateAdjustedCodec.INSTANCE;
    }

    /** {@code POST /stock/counts}. */
    public static final class Contract extends ActionContract<InventoryCreate, Adjusted, Outcome> {

        private final ActionBody<Inventory> inventory = body(Inventory.CODEC, Inventory.class, "The count");

        private Contract() {
            super(HttpMethod.POST, "/stock/counts", "stock",
                    "Applies an inventory count (profile MANAGER)",
                    ActionAnswer.of(Adjusted.CODEC, Adjusted.class),
                    Api.Error.FORBIDDEN,
                    StockStructs.Error.UNIT_NOT_YOURS,
                    StockStructs.Error.NO_STOCK,
                    StockStructs.Error.INVALID_QUANTITY);
        }

        @Override
        protected void write(ActionRequest request, InventoryCreate action) {
            request.setBody(this.inventory, action.inventory());
        }

        @Override
        protected InventoryCreate read(ActionRequest request) {
            return new InventoryCreate()
                    .withInventory(request.body(this.inventory));
        }

        @Override
        protected Outcome outcome(ApiReply<Adjusted> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
