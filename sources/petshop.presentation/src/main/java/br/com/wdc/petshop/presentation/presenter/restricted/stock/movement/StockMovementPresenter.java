package br.com.wdc.petshop.presentation.presenter.restricted.stock.movement;

import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.cube.AbstractCubePresenter;
import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.Delivery;
import br.com.wdc.framework.cube.FormChecks;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.ScopeSlot;
import br.com.wdc.petshop.api.catalog.CatalogStructs;
import br.com.wdc.petshop.api.catalog.CatalogStructs.ProductDetail;
import br.com.wdc.petshop.api.catalog.ProductGet;
import br.com.wdc.petshop.api.stock.StockMovementCreate;
import br.com.wdc.petshop.api.stock.StockMovementCreate.NewMovement;
import br.com.wdc.petshop.api.stock.StockMovementQuery;
import br.com.wdc.petshop.api.stock.StockStructs.MovementRow;
import br.com.wdc.petshop.api.stock.StockStructs.StockMovementKind;
import br.com.wdc.petshop.i18n.Message;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.i18n.TypedNumbers;
import br.com.wdc.petshop.presentation.ApiErrorMessages;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.component.productpicker.ProductPickerPresenter;
import br.com.wdc.petshop.presentation.component.productpicker.ProductPickerScope.ProductOption;
import br.com.wdc.petshop.presentation.presenter.restricted.stock.StockKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.stock.StockPresenter;
import br.com.wdc.petshop.presentation.presenter.restricted.stock.movement.StockMovementScope.Recent;

/**
 * A movement of a product's stock at the unit being worked in, in a dialog over the stock: in, out, or an adjustment by
 * a difference, never below zero. The product comes in the address or is picked here (the picker offers the unit's, the
 * inactive ones too), and with it its stock and last movements; a product that does not exist leaves the address in
 * place. Saved, it tells the stock and closes in place of itself; closed, it tells nobody.
 */
public class StockMovementPresenter extends AbstractCubePresenter<PetshopApplication, StockMovementScope> {

    /** How many of the last movements show. */
    public static final int RECENT = 6;

    /** The largest quantity a movement moves. */
    public static final int MAX_QUANTITY = 100_000;

    private final ProductPickerPresenter picker;

    /** The modal layer, from the level above on each trip: the release takes the dialog away. */
    private ScopeSlot modalSlot;

    private StockPresenter owner;

    private final Prop<Long> unitId = state("unitId");

    /** The product and the unit of what the dialog shows (or has on its way). */
    private record Mark(Long productId, Long unitId) {
    }

    private final Prop<Mark> loadedFor = state("loadedFor");

    private record Loaded(Mark mark, ProductDetail product, List<MovementRow> movements) {
    }

    private final Delivery<Loaded> load = this.<Loaded>delivery(this::loaded, this::loadFailed);

    /** The quantity's check: at once once typed, also when empty once a save was tried. */
    private final FormChecks<Message> form;

    public StockMovementPresenter(PetshopApplication app) {
        super(app, new StockMovementScope());
        this.form = checksOf(this.scope);
        this.picker = new ProductPickerPresenter(this, this::onPick, () -> new ProductPickerPresenter.Filter(null,
                this.unitId.get(), true));
        var s = this.scope;
        s.picker.set(this.picker.scope);
        s.onKind.bind(this::onKind);
        s.quantity.onInput(this::onQuantity);
        s.onChangeProduct.bind(this::onChangeProduct);
        s.onSave.bind(this::onSave);
        s.onClose.bind(this::onClose);
    }

    @Override
    public boolean applyParameters(CubeIntent intent, boolean initialization, boolean deepest) {
        var keys = new StockMovementKeys(this.app, intent);
        this.owner = keys.owner();
        this.unitId.set(keys.shell()
                .unitId());
        this.scope.unitName.set(StockPresenter.unitNameOf(this.app, this.unitId.get()));
        this.scope.kind.set(keys.kind());
        var product = keys.product();
        this.scope.product.set(product);
        // another product, or the shell switched the unit: the stock and the movements are the unit's
        var mark = new Mark(product, this.unitId.get());
        if (!mark.equals(this.loadedFor.get())) {
            open(mark);
        }
        enable();
        this.modalSlot = keys.modalSlot();
        this.modalSlot.setScope(this.scope);
        return true;
    }

    @Override
    public void publishParameters(CubeIntent intent) {
        new StockMovementKeys(this.app, intent).withProduct(this.scope.product.get())
                .withKind(this.scope.kind.get());
    }

    /** Only while the layer still shows this dialog: from one dialog to another, the next one holds it already. */
    @Override
    public void release() {
        if (this.modalSlot != null && this.app.getRootScope().modal.get() == this.scope) {
            this.modalSlot.setScope(null);
        }
        super.release();
    }

    // :: Events

    private void onPick(Long productId) {
        if (!Objects.equals(productId, this.scope.product.get())) {
            this.scope.product.set(productId);
            this.picker.show(this.picker.optionOf(productId));
            open(new Mark(productId, this.unitId.get()));
            enable();
        }
    }

    private void onKind(StockMovementKind kind) {
        if (kind != null && kind != this.scope.kind.get()) {
            this.scope.kind.set(kind);
            enable();
        }
    }

    private void onQuantity(String typed) {
        enable();
    }

    private void onChangeProduct() {
        this.scope.product.set(null);
        this.picker.show(null);
        open(new Mark(null, this.unitId.get()));
        enable();
    }

    /** Saved: the stock is told, and the dialog closes in place of itself. */
    private void onSave() {
        var s = this.scope;
        this.form.submit();
        enable();
        var delta = delta();
        if (!Boolean.TRUE.equals(s.canSave.get()) || delta == null) {
            return;
        }
        s.failure.set(null);
        var kind = s.kind.get();
        try {
            this.app.actions()
                    .run(new StockMovementCreate().withMovement(new NewMovement(this.unitId.get(), s.product.get(),
                            kind, kind == StockMovementKind.ADJUSTMENT ? delta : Math.abs(delta))));
        } catch (ApiException refused) {
            if (!ApiErrorMessages.isTheRequests(refused)) {
                throw refused;
            }
            s.failure.set(ApiErrorMessages.of(refused));
            return;
        }
        if (this.owner != null) {
            this.owner.refresh();
        }
        new StockKeys(this.app).flipReplacing();
    }

    /** Back to the stock, as it is: nothing changed, nobody told. */
    private void onClose() {
        new StockKeys(this.app).flipReplacing();
    }

    // :: Loading

    private void open(Mark mark) {
        this.loadedFor.set(mark);
        var s = this.scope;
        s.recent.set(List.of());
        s.current.set(0);
        s.minimum.set(0);
        if (mark.productId() == null) {
            s.productName.set("");
            s.sku.set("");
            s.loading.set(false);
            this.picker.show(null);
            return;
        }
        s.loading.set(true);
        this.load.start(() -> new Loaded(mark, this.app.actions()
                .run(new ProductGet().withProductId(mark.productId()))
                .product(),
                this.app.actions()
                        .run(new StockMovementQuery()
                                .withUnitId(mark.unitId())
                                .withProductId(mark.productId()))
                        .movements()));
    }

    private void loaded(Loaded loaded) {
        var s = this.scope;
        var product = loaded.product();
        var level = product.levels()
                .stream()
                .filter(each -> Objects.equals(each.unitId(), loaded.mark()
                        .unitId()))
                .findFirst()
                .orElse(null);
        s.loading.set(false);
        s.productName.set(product.name());
        s.sku.set(product.sku());
        s.current.set(level == null ? 0 : level.quantity());
        s.minimum.set(level == null ? 0 : level.minimum());
        this.picker.show(new ProductOption(product.id(), product.sku(), product.name(), product.price(), level == null
                ? 0
                : level.quantity()));
        s.recent.set(loaded.movements()
                .stream()
                .limit(RECENT)
                .map(movement -> new Recent(movement.id(), movement.at(), movement.kind(), movement.quantity()))
                .toList());
        enable();
    }

    private void loadFailed(Exception caught) {
        var s = this.scope;
        s.loading.set(false);
        if (caught instanceof ApiException refused && refused.code()
                .equals(CatalogStructs.Error.PRODUCT_NOT_FOUND.code())) {
            // a product that does not exist leaves the address, in place
            s.failure.set(Messages.stockMovementNotFound(String.valueOf(s.product.get())));
            s.product.set(null);
            this.loadedFor.set(new Mark(null, this.unitId.get()));
            this.picker.show(null);
            enable();
            this.app.replaceHistoryEntry();
            return;
        }
        this.loadedFor.set(null);
        s.failure.set(caught instanceof ApiException refused ? ApiErrorMessages.of(refused)
                : Messages.stockMovementLoadFailed());
    }

    // :: State

    /** The quantity typed, with the kind's sign (an adjustment's may be negative); {@code null}: none valid. */
    private Integer delta() {
        var value = TypedNumbers.whole(this.scope.quantity.get(), -MAX_QUANTITY, MAX_QUANTITY);
        var kind = this.scope.kind.get();
        if (value == null || value == 0 || kind != StockMovementKind.ADJUSTMENT && value < 0) {
            return null;
        }
        return kind == StockMovementKind.OUT ? -value : value;
    }

    private void enable() {
        var s = this.scope;
        var delta = delta();
        var current = s.current.get();
        var short_ = delta != null && current + delta < 0;
        this.form.check();
        s.after.set(delta == null || short_ ? null : current + delta);
        s.canSave.set(s.product.get() != null && !Boolean.TRUE.equals(s.loading.get()) && delta != null && !short_);
    }

    private FormChecks<Message> checksOf(StockMovementScope s) {
        return this.<Message>formChecks().atOnce(s.quantity, typed -> typed.isBlank() ? null : quantityError())
                .onSubmit(s.quantity, _ -> quantityError());
    }

    /** What is wrong with the quantity typed: none valid for the kind, or more than the stock holds. */
    private Message quantityError() {
        var delta = delta();
        if (delta == null) {
            return this.scope.kind.get() == StockMovementKind.ADJUSTMENT ? Messages.stockMovementDiffError()
                    : Messages.stockMovementQuantityError();
        }
        var current = this.scope.current.get();
        return current + delta < 0 ? Messages.stockMovementNoStock(String.valueOf(current)) : null;
    }
}
