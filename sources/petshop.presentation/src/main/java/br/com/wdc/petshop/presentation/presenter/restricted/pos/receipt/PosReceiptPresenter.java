package br.com.wdc.petshop.presentation.presenter.restricted.pos.receipt;

import java.nio.charset.StandardCharsets;
import java.util.Objects;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.cube.AbstractCubePresenter;
import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.Delivery;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.ScopeSlot;
import br.com.wdc.petshop.api.sale.SaleReceiptGet;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.presentation.ApiErrorMessages;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.pos.PosKeys;

/**
 * The receipt of the sale of the address, in a dialog over the point of sale; closing goes back to it, with an empty
 * cart (the sale paid left it), in place of the receipt: Back does not open it again.
 */
public class PosReceiptPresenter extends AbstractCubePresenter<PetshopApplication, PosReceiptScope> {

    /** The modal layer, from the level above on each trip: the release takes the dialog away. */
    private ScopeSlot modalSlot;

    /** The receipt at hand (or on its way); {@code null} after a failure. */
    private final Prop<Long> loadedFor = state("loadedFor");

    private record Receipt(long saleId, String html) {
    }

    private final Delivery<Receipt> load = this.<Receipt>delivery(this::loaded, this::loadFailed);

    public PosReceiptPresenter(PetshopApplication app) {
        super(app, new PosReceiptScope());
        this.scope.onClose.bind(this::onClose);
        this.scope.onRetry.bind(this::onRetry);
    }

    @Override
    public boolean applyParameters(CubeIntent intent, boolean initialization, boolean deepest) {
        var keys = new PosReceiptKeys(this.app, intent);
        var saleId = new PosReceiptKeys(this.app, intent).receiptSale();
        this.scope.receiptSale.set(saleId);
        if (saleId == null) {
            this.loadedFor.set(null);
            this.scope.error.set(Messages.posReceiptNoSale());
        } else if (!saleId.equals(this.loadedFor.get())) {
            open(saleId);
        }
        this.modalSlot = keys.modalSlot();
        this.modalSlot.setScope(this.scope);
        return true;
    }

    @Override
    public void publishParameters(CubeIntent intent) {
        new PosReceiptKeys(this.app, intent).withReceiptSale(this.scope.receiptSale.get());
    }

    /** Only while the layer still shows this dialog: from one dialog to another, the next one holds it already. */
    @Override
    public void release() {
        if (this.modalSlot != null && this.app.getRootScope().modal.get() == this.scope) {
            this.modalSlot.setScope(null);
        }
        super.release();
    }

    private void onClose() {
        new PosKeys(this.app).withSale(null)
                .flipReplacing();
    }

    private void onRetry() {
        var saleId = this.scope.receiptSale.get();
        if (saleId != null) {
            open(saleId);
        }
    }

    private void open(long saleId) {
        this.loadedFor.set(saleId);
        this.scope.loading.set(true);
        this.scope.error.set(null);
        this.load.start(() -> new Receipt(saleId, new String(this.app.actions()
                .run(new SaleReceiptGet().withSaleId(saleId))
                .receipt(), StandardCharsets.UTF_8)));
    }

    private void loaded(Receipt receipt) {
        if (Objects.equals(receipt.saleId(), this.scope.receiptSale.get())) {
            this.scope.loading.set(false);
            this.scope.html.set(receipt.html());
        }
    }

    private void loadFailed(Exception caught) {
        this.loadedFor.set(null);
        this.scope.loading.set(false);
        this.scope.error.set(caught instanceof ApiException refused ? ApiErrorMessages.of(refused)
                : PetshopApplication.unexpectedError(caught));
    }
}
