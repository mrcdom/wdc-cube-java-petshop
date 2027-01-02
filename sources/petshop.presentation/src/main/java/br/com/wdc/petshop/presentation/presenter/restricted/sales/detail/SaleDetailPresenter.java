package br.com.wdc.petshop.presentation.presenter.restricted.sales.detail;

import java.nio.charset.StandardCharsets;
import java.util.Objects;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.cube.AbstractCubePresenter;
import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.Delivery;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.ScopeSlot;
import br.com.wdc.petshop.api.sale.SaleGet;
import br.com.wdc.petshop.api.sale.SaleReceiptGet;
import br.com.wdc.petshop.api.sale.SaleStructs;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleDetail;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleStatus;
import br.com.wdc.petshop.api.sale.SaleUpdate;
import br.com.wdc.petshop.api.sale.SaleUpdate.SaleChanges;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.presentation.ApiErrorMessages;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.sales.SalesKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.sales.SalesPresenter;
import br.com.wdc.petshop.presentation.presenter.restricted.sales.detail.SaleDetailScope.ItemLine;
import br.com.wdc.petshop.presentation.presenter.restricted.sales.detail.SaleDetailScope.PaymentLine;

/**
 * A sale, in a dialog over the sales' list: the sale of the address, its receipt (the server's HTML, in the scope) and
 * its cancellation (a manager refunds a paid sale). Whoever changes the sale tells the list ({@code refresh}); closing
 * tells nobody.
 */
public class SaleDetailPresenter extends AbstractCubePresenter<PetshopApplication, SaleDetailScope> {

    /** The modal layer, from the level above on each trip: the release takes the dialog away. */
    private ScopeSlot modalSlot;

    private SalesPresenter owner;

    /** The sale at hand, or on its way; {@code null} after a failure. */
    private final Prop<Long> loadedFor = state("loadedFor");

    private final Delivery<SaleDetail> load = this.<SaleDetail>delivery(this::loaded, this::loadFailed);

    /** The receipt's HTML, with the sale it is of. */
    private record Receipt(long saleId, String html) {
    }

    private final Delivery<Receipt> receipt = this.<Receipt>delivery(this::receiptLoaded, this::receiptFailed);

    public SaleDetailPresenter(PetshopApplication app) {
        super(app, new SaleDetailScope());
        var s = this.scope;
        s.onClose.bind(this::onClose);
        s.onCancel.bind(this::onCancel);
        s.onShowReceipt.bind(this::onShowReceipt);
        s.onHideReceipt.bind(this::onHideReceipt);
        s.onRetry.bind(this::onRetry);
    }

    @Override
    public boolean applyParameters(CubeIntent intent, boolean initialization, boolean deepest) {
        var keys = new SaleDetailKeys(this.app, intent);
        this.owner = keys.owner();
        var saleId = keys.sale();
        this.scope.sale.set(saleId);
        if (saleId == null) {
            this.loadedFor.set(null);
            this.scope.error.set(1, Messages.salesDetailNoSale());
        } else if (!saleId.equals(this.loadedFor.get())) {
            open(saleId);
        }
        this.modalSlot = keys.modalSlot();
        this.modalSlot.setScope(this.scope);
        return true;
    }

    @Override
    public void publishParameters(CubeIntent intent) {
        new SaleDetailKeys(this.app, intent).withSale(this.scope.sale.get());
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

    /** In place of the dialog, as Back would: the list stays as it is. */
    private void onClose() {
        new SalesKeys(this.app).flipReplacing();
    }

    /** Asks first: a cancelled sale is not reopened. */
    private void onCancel() {
        var saleId = this.scope.sale.get();
        if (saleId == null || !Boolean.TRUE.equals(this.scope.canCancel.get())) {
            return;
        }
        this.app.getDialogs()
                .confirm(this, Messages.salesDetailCancelText(), Messages.salesDetailCancelTitle(saleId), yes -> {
                    // the sale asked about, still the one on show
                    if (Boolean.TRUE.equals(yes) && saleId.equals(this.scope.sale.get())) {
                        cancel(saleId);
                    }
                });
    }

    /** Refunds the paid sale; the list is told. */
    private void cancel(long saleId) {
        this.scope.error.clear();
        SaleDetail changed;
        try {
            changed = this.app.actions()
                    .run(new SaleUpdate()
                            .withSaleId(saleId)
                            .withChanges(new SaleChanges(SaleStatus.CANCELLED, null, null)))
                    .sale();
        } catch (ApiException refused) {
            if (ApiErrorMessages.isTheRequests(refused)) {
                this.scope.error.set(2, ApiErrorMessages.of(refused));
                return;
            }
            throw refused;
        }
        show(changed);
        this.scope.receiptHtml.set(null);
        if (this.owner != null) {
            this.owner.refresh();
        }
    }

    /** The receipt's HTML, read off the turn; the view shows it in a frame with no scripts. */
    private void onShowReceipt() {
        var saleId = this.scope.sale.get();
        if (saleId == null || Boolean.TRUE.equals(this.scope.loadingReceipt.get())) {
            return;
        }
        this.scope.loadingReceipt.set(true);
        this.receipt.start(() -> new Receipt(saleId, new String(this.app.actions()
                .run(new SaleReceiptGet().withSaleId(saleId))
                .receipt(), StandardCharsets.UTF_8)));
    }

    private void onHideReceipt() {
        this.scope.receiptHtml.set(null);
    }

    private void receiptLoaded(Receipt receipt) {
        this.scope.loadingReceipt.set(false);
        if (Objects.equals(receipt.saleId(), this.scope.sale.get())) {
            this.scope.receiptHtml.set(receipt.html());
        }
    }

    private void receiptFailed(Exception caught) {
        this.scope.loadingReceipt.set(false);
        if (caught instanceof ApiException refused && ApiErrorMessages.isTheRequests(refused)) {
            this.scope.error.set(5, ApiErrorMessages.of(refused));
        } else {
            this.scope.error.set(6, PetshopApplication.unexpectedError(caught));
        }
    }

    private void onRetry() {
        var saleId = this.scope.sale.get();
        if (saleId != null) {
            open(saleId);
        }
    }

    // :: Loading

    private void open(long saleId) {
        this.loadedFor.set(saleId);
        var s = this.scope;
        s.loading.set(true);
        s.error.clear();
        s.receiptHtml.set(null);
        this.load.start(() -> this.app.actions()
                .run(new SaleGet().withSaleId(saleId))
                .sale());
    }

    private void loaded(SaleDetail detail) {
        if (!Objects.equals(detail.sale()
                .id(), this.scope.sale.get())) {
            return;
        }
        this.scope.loading.set(false);
        this.scope.error.clear();
        show(detail);
    }

    private void loadFailed(Exception caught) {
        this.loadedFor.set(null);
        this.scope.loading.set(false);
        if (caught instanceof ApiException refused && ApiErrorMessages.isTheRequests(refused)) {
            this.scope.error.set(3, ApiErrorMessages.of(refused));
        } else {
            this.scope.error.set(4, PetshopApplication.unexpectedError(caught));
        }
    }

    private void show(SaleDetail detail) {
        var s = this.scope;
        var sale = detail.sale();
        s.at.set(sale.at());
        s.unitName.set(sale.unitName());
        s.sellerName.set(sale.sellerName());
        s.customerName.set(sale.customerName());
        s.status.set(sale.status());
        s.total.set(sale.total());
        s.items.set(detail.items()
                .stream()
                .map(item -> new ItemLine(item.kind(), item.refId(), item.name(), item.quantity(), item.price(), item
                        .discount(), item.subtotal()))
                .toList());
        s.payments.set(sale.payments()
                .stream()
                .map(payment -> new PaymentLine(payment.method(), payment.amount(), payment.installments()))
                .toList());
        var profile = this.app.getProfile();
        s.canCancel.set(sale.status() == SaleStatus.PAID && profile != null && SaleStructs.REFUNDERS.contains(profile
                .profile()));
    }
}
