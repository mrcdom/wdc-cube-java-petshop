package br.com.wdc.petshop.presentation.presenter.restricted.stock.movement;

import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.api.stock.StockStructs.StockMovementKind;
import br.com.wdc.petshop.i18n.Message;

/**
 * A movement of a product's stock at the unit ({@link StockMovementPresenter}): the product (picked here when none
 * came), its stock and minimum, the kind, the quantity typed and what the stock becomes, and its last movements.
 */
public class StockMovementScope extends Scope {

    public static final String CLASS_ID = "0b666ed81d6d";

    /** The product picker, while no product is chosen. */
    public final Prop<Scope> picker = prop();

    /** The product; {@code null}: none chosen. */
    public final Prop<Long> product = prop();

    public final Prop<String> productName = prop("");

    public final Prop<String> sku = prop("");

    public final Prop<String> unitName = prop("");

    /** The product's stock at the unit, before the movement. */
    public final Prop<Integer> current = prop(0);

    public final Prop<Integer> minimum = prop(0);

    /** The kinds, in their order. */
    public final Prop<List<StockMovementKind>> kinds = prop(List.of(StockMovementKind.values()));

    /** IN, OUT or ADJUSTMENT. */
    public final Prop<StockMovementKind> kind = prop(StockMovementKind.IN);

    /** The quantity (an adjustment's difference), as typed. */
    public final Prop<String> quantity = prop("");

    /** What the stock becomes; {@code null}: no quantity yet. */
    public final Prop<Integer> after = prop();

    /** What is wrong with the quantity; {@code null}: nothing (or nothing typed yet). */
    public final Prop<Message> quantityError = prop();

    /** The product's last movements at the unit, the most recent first. */
    public final Prop<List<Recent>> recent = prop(List.of());

    public final Prop<Boolean> loading = prop(false);

    /** A save was tried: a missing quantity shows. */
    public final Prop<Boolean> submitted = prop(false);

    public final Prop<Boolean> canSave = prop(false);

    /** Why the save was refused, or the product could not come (kept: a failed navigation does not take it back). */
    public final Prop<Message> failure = keptProp(null);

    public final EventOf<StockMovementKind> onKind = eventOf(1, FormParam.asEnum("p.kind", StockMovementKind.class));

    public final EventOf<String> onSyncQuantity = silentEventOf(2, FormParam.asString("p.quantity"));

    /** Picks another product. */
    public final Event onChangeProduct = event(3);

    public final Event onSave = event(4);

    /** Back to the stock, as it is. */
    public final Event onClose = event(5);

    /** A recent movement of the product at the unit */
    public static final class Recent {

        public Long id;

        /** When, YYYY-MM-DDTHH:MM */
        public String at;

        /** IN, OUT or ADJUSTMENT */
        public StockMovementKind kind;

        /** Negative left the stock */
        public Integer quantity;

        public Recent() {
        }

        public Recent(Long id, String at, StockMovementKind kind, Integer quantity) {
            this.id = id;
            this.at = at;
            this.kind = kind;
            this.quantity = quantity;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Recent that && Objects.equals(this.id, that.id) && Objects.equals(this.at, that.at) && Objects.equals(this.kind, that.kind) && Objects.equals(this.quantity, that.quantity);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.id, this.at, this.kind, this.quantity);
        }
    }
}
