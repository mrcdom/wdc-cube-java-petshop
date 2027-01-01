package br.com.wdc.petshop.presentation.presenter.restricted.suppliers.detail.order;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.cube.AbstractCubePresenter;
import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.Delivery;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.ScopeSlot;
import br.com.wdc.petshop.api.profile.ProfileQuery.UnitSummary;
import br.com.wdc.petshop.api.supplier.PurchaseOrderCreate;
import br.com.wdc.petshop.api.supplier.PurchaseOrderCreate.NewOrder;
import br.com.wdc.petshop.api.supplier.PurchaseOrderQuery;
import br.com.wdc.petshop.api.supplier.PurchaseOrderUpdate;
import br.com.wdc.petshop.api.supplier.PurchaseOrderUpdate.OrderChanges;
import br.com.wdc.petshop.api.supplier.SupplierGet;
import br.com.wdc.petshop.api.supplier.SupplierStructs.OrderItemFields;
import br.com.wdc.petshop.api.supplier.SupplierStructs.OrderRow;
import br.com.wdc.petshop.api.supplier.SupplierStructs.PurchaseOrderStatus;
import br.com.wdc.petshop.api.supplier.SupplierStructs.SupplierRow;
import br.com.wdc.petshop.i18n.Message;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.i18n.TypedNumbers;
import br.com.wdc.petshop.presentation.ApiErrorMessages;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.component.productpicker.ProductPickerPresenter;
import br.com.wdc.petshop.presentation.presenter.restricted.suppliers.detail.SupplierDetailKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.suppliers.detail.SupplierDetailPresenter;
import br.com.wdc.petshop.presentation.presenter.restricted.suppliers.detail.order.SupplierOrderScope.ItemLine;
import br.com.wdc.petshop.presentation.presenter.restricted.suppliers.list.SupplierListKeys;

/**
 * A purchase order of the record's supplier, in a dialog over the record, for the unit being worked in: the items are
 * the supplier's products (the picker offers no other), saved as a draft, then sent and received (the stock comes in,
 * on the server). Each step that changed the order tells the record ({@code refreshOrders}); closing tells nobody.
 */
public class SupplierOrderPresenter extends AbstractCubePresenter<PetshopApplication, SupplierOrderScope> {

    /** The largest quantity of an item. */
    public static final int MAX_QUANTITY = 100_000;

    private final ProductPickerPresenter picker;

    /** The modal layer, from the level above on each trip: the release takes the dialog away. */
    private ScopeSlot modalSlot;

    private SupplierDetailPresenter detail;

    private final Prop<Long> supplierId = state("supplierId");

    private final Prop<Long> unitId = state("unitId");

    /** The order at hand (or on its way): {@code supplier:order}, or {@code supplier:new}. */
    private final Prop<String> loadedFor = state("loadedFor");

    private final Delivery<Loaded> load = this.<Loaded>delivery(this::loaded, this::loadFailed);

    private record Loaded(long supplierId, Long orderId, SupplierRow supplier, OrderRow order) {
    }

    public SupplierOrderPresenter(PetshopApplication app) {
        super(app, new SupplierOrderScope());
        this.picker = new ProductPickerPresenter(this, this::onPick, () -> new ProductPickerPresenter.Filter(
                this.supplierId.get(), this.unitId.get(), false));
        this.picker.scope.caption.set(Messages.suppliersOrderPickerCaption());
        var s = this.scope;
        s.picker.set(this.picker.scope);
        s.quantity.onInput(this::onQuantity);
        s.onAddItem.bind(this::onAddItem);
        s.onSetQuantity.bind(this::onSetQuantity);
        s.onRemoveItem.bind(this::onRemoveItem);
        s.onSave.bind(this::onSave);
        s.onSend.bind(this::onSend);
        s.onReceive.bind(this::onReceive);
        s.onClose.bind(this::onClose);
    }

    @Override
    public boolean applyParameters(CubeIntent intent, boolean initialization, boolean deepest) {
        var keys = new SupplierOrderKeys(this.app, intent);
        this.supplierId.set(keys.supplier());
        if (this.supplierId.get() == null) {
            // an order without a supplier is none: the list, with the intent in transit
            this.app.flip(SupplierListKeys.PLACE, intent);
            return false;
        }
        this.detail = keys.detail();
        var shell = keys.shell();
        this.unitId.set(shell.unitId());
        var profile = this.app.getProfile();
        this.scope.unitName.set(profile == null ? ""
                : profile.units()
                        .stream()
                        .filter(unit -> Objects.equals(unit.id(), this.unitId.get()))
                        .map(UnitSummary::name)
                        .findFirst()
                        .orElse(""));
        var orderId = keys.order();
        this.scope.order.set(orderId);
        if (!Objects.equals(markOf(this.supplierId.get(), orderId), this.loadedFor.get())) {
            open(this.supplierId.get(), orderId);
        }
        this.modalSlot = keys.modalSlot();
        this.modalSlot.setScope(this.scope);
        return true;
    }

    @Override
    public void publishParameters(CubeIntent intent) {
        new SupplierOrderKeys(this.app, intent).withOrder(this.scope.order.get());
    }

    /** Only while the layer still shows this dialog: from one dialog to another, the next one holds it already. */
    @Override
    public void release() {
        if (this.modalSlot != null && this.app.getRootScope().modal.get() == this.scope) {
            this.modalSlot.setScope(null);
        }
        super.release();
    }

    // :: The items

    private void onPick(Long productId) {
        this.scope.pickedId.set(productId);
        this.picker.show(this.picker.optionOf(productId));
        enable();
    }

    private void onQuantity(String typed) {
        var kept = typed == null ? "" : typed.replaceAll("\\D", "");
        if (kept.length() > 6) {
            kept = kept.substring(0, 6);
        }
        this.scope.quantity.set(kept);
        enable();
    }

    /** The product chosen, in the quantity typed: a new item, or more of the one the order has. */
    private void onAddItem() {
        var s = this.scope;
        var productId = s.pickedId.get();
        var quantity = quantity();
        if (!Boolean.TRUE.equals(s.editable.get()) || productId == null || quantity == null) {
            return;
        }
        var items = new ArrayList<>(s.items.get());
        var index = indexOf(items, productId);
        if (index >= 0) {
            var item = items.get(index);
            items.set(index, new ItemLine(item.productId, item.sku, item.productName, Math.min(item.quantity
                    + quantity, MAX_QUANTITY), item.cost));
        } else {
            var row = this.picker.rowOf(productId);
            if (row == null) {
                return;
            }
            items.add(new ItemLine(row.id(), row.sku(), row.name(), quantity, row.cost() == null ? 0 : row.cost()));
        }
        s.items.set(List.copyOf(items));
        s.dirty.set(true);
        s.pickedId.set(null);
        s.quantity.set("1");
        this.picker.show(null);
        enable();
    }

    private void onSetQuantity(Long productId, Integer quantity) {
        if (!Boolean.TRUE.equals(this.scope.editable.get()) || productId == null || quantity == null) {
            return;
        }
        if (quantity <= 0) {
            onRemoveItem(productId);
            return;
        }
        this.scope.items.set(this.scope.items.get()
                .stream()
                .map(item -> Objects.equals(item.productId, productId) ? new ItemLine(item.productId, item.sku,
                        item.productName, Math.min(quantity, MAX_QUANTITY), item.cost) : item)
                .toList());
        this.scope.dirty.set(true);
        enable();
    }

    private void onRemoveItem(Long productId) {
        if (!Boolean.TRUE.equals(this.scope.editable.get())) {
            return;
        }
        this.scope.items.set(this.scope.items.get()
                .stream()
                .filter(item -> !Objects.equals(item.productId, productId))
                .toList());
        this.scope.dirty.set(true);
        enable();
    }

    // :: The steps

    private void onSave() {
        if (save()) {
            this.scope.notice.set(Messages.suppliersOrderDraftSaved());
        }
    }

    private void onSend() {
        if (Boolean.TRUE.equals(this.scope.canSend.get()) && save()) {
            advance(PurchaseOrderStatus.SENT, Messages.suppliersOrderSent());
        }
    }

    private void onReceive() {
        if (Boolean.TRUE.equals(this.scope.canReceive.get())) {
            advance(PurchaseOrderStatus.RECEIVED, Messages.suppliersOrderReceived());
        }
    }

    /** In place of the dialog, as Back would: the record stays as it is. */
    private void onClose() {
        new SupplierDetailKeys(this.app).flipReplacing();
    }

    /** Saves the draft (made, or its items replaced); whether it went. A refusal shows in the dialog. */
    private boolean save() {
        var s = this.scope;
        if (this.supplierId.get() == null || this.unitId.get() == null || s.items.get()
                .isEmpty() || !Boolean.TRUE.equals(s.editable.get())) {
            return false;
        }
        var orderId = s.order.get();
        if (!Boolean.TRUE.equals(s.dirty.get()) && orderId != null) {
            return true;
        }
        var items = s.items.get()
                .stream()
                .map(item -> new OrderItemFields(item.productId, item.quantity, item.cost))
                .toList();
        s.notice.set(null);
        OrderRow saved;
        try {
            if (orderId == null) {
                saved = this.app.actions()
                        .run(new PurchaseOrderCreate()
                                .withSupplierId(this.supplierId.get())
                                .withOrder(new NewOrder(this.unitId.get(), items)))
                        .order();
                // the order now has a number: written over the entry, so Back skips the empty order
                this.app.replaceHistoryEntry();
                s.order.set(saved.id());
                this.loadedFor.set(markOf(this.supplierId.get(), saved.id()));
            } else {
                saved = this.app.actions()
                        .run(new PurchaseOrderUpdate()
                                .withSupplierId(this.supplierId.get())
                                .withOrderId(orderId)
                                .withChanges(new OrderChanges(null, items)))
                        .order();
            }
        } catch (ApiException refused) {
            if (ApiErrorMessages.isTheRequests(refused)) {
                s.notice.set(ApiErrorMessages.of(refused));
                return false;
            }
            throw refused;
        }
        showOrder(saved);
        notifyDetail();
        return true;
    }

    private void advance(PurchaseOrderStatus status, Message done) {
        var orderId = this.scope.order.get();
        if (orderId == null) {
            return;
        }
        OrderRow moved;
        try {
            moved = this.app.actions()
                    .run(new PurchaseOrderUpdate()
                            .withSupplierId(this.supplierId.get())
                            .withOrderId(orderId)
                            .withChanges(new OrderChanges(status, null)))
                    .order();
        } catch (ApiException refused) {
            if (ApiErrorMessages.isTheRequests(refused)) {
                this.scope.notice.set(ApiErrorMessages.of(refused));
                return;
            }
            throw refused;
        }
        showOrder(moved);
        this.scope.notice.set(done);
        notifyDetail();
    }

    /** Whoever changes the data tells the list's owner. */
    private void notifyDetail() {
        if (this.detail != null) {
            this.detail.refreshOrders();
        }
    }

    // :: Loading

    private void open(long supplierId, Long orderId) {
        var s = this.scope;
        this.loadedFor.set(markOf(supplierId, orderId));
        s.loading.set(true);
        s.notice.set(null);
        s.items.set(List.of());
        s.pickedId.set(null);
        s.quantity.set("1");
        this.picker.show(null);
        enable();
        this.load.start(() -> {
            var supplier = this.app.actions()
                    .run(new SupplierGet().withSupplierId(supplierId))
                    .supplier();
            var order = orderId == null ? null
                    : this.app.actions()
                            .run(new PurchaseOrderQuery().withSupplierId(supplierId))
                            .orders()
                            .stream()
                            .filter(each -> Objects.equals(each.id(), orderId))
                            .findFirst()
                            .orElse(null);
            return new Loaded(supplierId, orderId, supplier, order);
        });
    }

    private void loaded(Loaded loaded) {
        var s = this.scope;
        if (!Objects.equals(markOf(loaded.supplierId(), loaded.orderId()), this.loadedFor.get())) {
            return;
        }
        s.loading.set(false);
        s.supplierName.set(loaded.supplier()
                .name());
        if (loaded.orderId() != null && loaded.order() == null) {
            // not the supplier's (or gone): a new order in its place, the address set right in place
            s.notice.set(Messages.suppliersOrderNotOfSupplier(loaded.orderId()));
            this.app.replaceHistoryEntry();
            s.order.set(null);
            this.loadedFor.set(markOf(loaded.supplierId(), null));
        }
        if (loaded.order() != null) {
            showOrder(loaded.order());
        } else {
            s.status.set(PurchaseOrderStatus.DRAFT);
            s.createdAt.set("");
            s.items.set(List.of());
            s.dirty.set(false);
            enable();
        }
    }

    private void loadFailed(Exception caught) {
        this.loadedFor.set(null);
        this.scope.loading.set(false);
        this.scope.notice.set(Messages.suppliersOrderOpenFailed());
    }

    private void showOrder(OrderRow order) {
        var s = this.scope;
        s.status.set(order.status());
        s.createdAt.set(order.createdAt());
        s.items.set(order.items()
                .stream()
                .map(item -> new ItemLine(item.productId(), item.sku(), item.productName(), item.quantity(), item
                        .cost()))
                .toList());
        s.dirty.set(false);
        enable();
    }

    private void enable() {
        var s = this.scope;
        var editable = s.status.get() == PurchaseOrderStatus.DRAFT && !s.saving.get() && !s.loading.get();
        var hasItems = !s.items.get()
                .isEmpty();
        s.editable.set(editable);
        this.picker.setEnabled(editable);
        s.canAdd.set(editable && s.pickedId.get() != null && quantity() != null);
        s.canSave.set(editable && hasItems && (s.dirty.get() || s.order.get() == null));
        s.canSend.set(editable && hasItems);
        s.canReceive.set(s.status.get() == PurchaseOrderStatus.SENT && !s.saving.get() && !s.loading.get());
    }

    /** The quantity typed, when it is 1 to {@link #MAX_QUANTITY}. */
    private Integer quantity() {
        return TypedNumbers.whole(this.scope.quantity.get(), 1, MAX_QUANTITY);
    }

    private static int indexOf(List<ItemLine> items, Long productId) {
        for (var i = 0; i < items.size(); i++) {
            if (Objects.equals(items.get(i).productId, productId)) {
                return i;
            }
        }
        return -1;
    }

    private static String markOf(Long supplierId, Long orderId) {
        return supplierId + ":" + (orderId == null ? "new" : orderId);
    }
}
