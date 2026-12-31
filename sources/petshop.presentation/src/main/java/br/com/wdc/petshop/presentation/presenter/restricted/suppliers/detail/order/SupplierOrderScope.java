package br.com.wdc.petshop.presentation.presenter.restricted.suppliers.detail.order;

import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.EventOf2;
import br.com.wdc.framework.cube.FieldProp;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.api.supplier.SupplierStructs.PurchaseOrderStatus;
import br.com.wdc.petshop.i18n.Message;

/**
 * A purchase order, in a dialog over the supplier's record ({@link SupplierOrderPresenter}): its items, their
 * quantities and total, and its status moving forward (draft, sent, received: the stock comes in). The product picker
 * offers the supplier's products alone.
 */
public class SupplierOrderScope extends Scope {

    public static final String CLASS_ID = "5ea8b858cd30";

    /** The order; {@code null}: a new one, not saved yet. */
    public final Prop<Long> order = prop("order");

    public final Prop<String> supplierName = prop("supplierName", "");

    /** DRAFT, SENT or RECEIVED. */
    public final Prop<PurchaseOrderStatus> status = prop("status", PurchaseOrderStatus.DRAFT);

    /** When it was made, {@code YYYY-MM-DDTHH:MM}; empty for a new one. */
    public final Prop<String> createdAt = prop("createdAt", "");

    /** The unit it is for: the one being worked in. */
    public final Prop<String> unitName = prop("unitName", "");

    public final Prop<List<ItemLine>> items = prop("items", List.of());

    /** The quantity of the item to add, as typed. */
    public final FieldProp<String> quantity = liveField(1, FormParam.asString("quantity"), "1");

    /** The product chosen to add; {@code null}: none. */
    public final Prop<Long> pickedId = prop("pickedId");

    /** The product picker (a component). */
    public final Prop<Scope> picker = prop("picker");

    public final Prop<Boolean> loading = prop("loading", false);

    public final Prop<Boolean> saving = prop("saving", false);

    /** Changed since it was shown or saved. */
    public final Prop<Boolean> dirty = prop("dirty", false);

    /** Its items change: a draft's, while nothing is on its way. */
    public final Prop<Boolean> editable = prop("editable", true);

    public final Prop<Boolean> canAdd = prop("canAdd", false);

    public final Prop<Boolean> canSave = prop("canSave", false);

    public final Prop<Boolean> canSend = prop("canSend", false);

    public final Prop<Boolean> canReceive = prop("canReceive", false);

    /** The result of the last step, or why it was refused; kept by a failed navigation. */
    public final Prop<Message> notice = keptProp("notice", null);

    /** Adds the product chosen, in the quantity typed (to its item, when the order has it). */
    public final Event onAddItem = event(2);

    /** An item's quantity: the product and the new quantity (0 or less removes it). */
    public final EventOf2<Long, Integer> onSetQuantity = eventOf2(3, FormParam.asLong("p.productId"), FormParam
            .asInt("p.quantity"));

    public final EventOf<Long> onRemoveItem = eventOf(4, FormParam.asLong("p.productId"));

    /** Saves the draft. */
    public final Event onSave = event(5);

    /** Saves the draft and sends it to the supplier. */
    public final Event onSend = event(6);

    /** The goods came: the items go into the unit's stock. */
    public final Event onReceive = event(7);

    /** Back to the record, as it is. */
    public final Event onClose = event(8);

    /** An item of the order. */
    public static final class ItemLine {

        public Long productId;

        public String sku;

        public String productName;

        public Integer quantity;

        /** The unit cost, in cents. */
        public Integer cost;

        public ItemLine() {
        }

        public ItemLine(Long productId, String sku, String productName, Integer quantity, Integer cost) {
            this.productId = productId;
            this.sku = sku;
            this.productName = productName;
            this.quantity = quantity;
            this.cost = cost;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof ItemLine that && Objects.equals(this.productId, that.productId) && Objects.equals(
                    this.sku, that.sku) && Objects.equals(this.productName, that.productName)
                    && Objects.equals(
                            this.quantity, that.quantity)
                    && Objects.equals(this.cost, that.cost);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.productId, this.sku, this.productName, this.quantity, this.cost);
        }
    }
}
