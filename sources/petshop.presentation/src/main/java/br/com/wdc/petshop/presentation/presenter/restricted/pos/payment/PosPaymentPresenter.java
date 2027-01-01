package br.com.wdc.petshop.presentation.presenter.restricted.pos.payment;

import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.cube.AbstractCubePresenter;
import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.Delivery;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.ScopeSlot;
import br.com.wdc.petshop.api.sale.PaymentAuthorize;
import br.com.wdc.petshop.api.sale.PaymentAuthorize.Authorizing;
import br.com.wdc.petshop.api.sale.PaymentAuthorize.Payments;
import br.com.wdc.petshop.api.sale.SaleGet;
import br.com.wdc.petshop.api.sale.SaleStructs.Payment;
import br.com.wdc.petshop.api.sale.SaleStructs.PaymentMethod;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleDetail;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleStatus;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.i18n.TypedNumbers;
import br.com.wdc.petshop.presentation.ApiErrorMessages;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.pos.PosKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.pos.PosPresenter;
import br.com.wdc.petshop.presentation.presenter.restricted.pos.receipt.PosReceiptKeys;

/**
 * The payment of the point of sale's draft, in a dialog over the cart; the method goes to the address. Confirming runs
 * the payment off the turn: the action waits for the demo's issuer and reports how far it got, the reports coming to
 * the scope as they go (pet shop D41), then decides (paid, or the card declined); paid, the receipt opens in place of
 * the dialog. A reload with the sale paid opens the receipt too; a card declined stays here, the cart as it was.
 */
public class PosPaymentPresenter extends AbstractCubePresenter<PetshopApplication, PosPaymentScope> {

    /** The most installments on credit. */
    public static final int MAX_INSTALLMENTS = 12;

    /** The smallest installment, in cents. */
    public static final int MIN_INSTALLMENT = 1000;

    /** The modal layer, from the level above on each trip: the release takes the dialog away. */
    private ScopeSlot modalSlot;

    private PosPresenter owner;

    /** The sale at hand (or on its way); {@code null} after a failure. */
    private final Prop<Long> loadedFor = state("loadedFor");

    /** What the payment came to: the sale paid, or why not. */
    private record Outcome(SaleDetail paid, ApiException refused) {
    }

    private final Delivery<SaleDetail> load = this.<SaleDetail>delivery(this::loaded, this::loadFailed);

    private final Delivery.Reporting<Outcome, Double> payment = this.<Outcome>delivery(this::settled,
            this::paymentFailed)
            .reporting(this::progressed);

    public PosPaymentPresenter(PetshopApplication app) {
        super(app, new PosPaymentScope());
        var s = this.scope;
        s.methods.set(List.of(PaymentMethod.values()));
        s.onMethod.bind(this::onMethod);
        s.onInstallments.bind(this::onInstallments);
        s.received.onInput(this::onReceived);
        s.onConfirm.bind(this::onConfirm);
        s.onClose.bind(this::onClose);
    }

    @Override
    public boolean applyParameters(CubeIntent intent, boolean initialization, boolean deepest) {
        var keys = new PosPaymentKeys(this.app, intent);
        this.owner = keys.owner();
        var saleId = keys.sale();
        this.scope.sale.set(saleId);
        this.scope.method.set(keys.method());
        if (saleId == null) {
            this.loadedFor.set(null);
            this.scope.error.set(Messages.posPaymentNoSale());
        } else if (!saleId.equals(this.loadedFor.get())) {
            open(saleId);
        }
        enable();
        this.modalSlot = keys.modalSlot();
        this.modalSlot.setScope(this.scope);
        return true;
    }

    @Override
    public void publishParameters(CubeIntent intent) {
        new PosPaymentKeys(this.app, intent).withMethod(this.scope.method.get());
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

    private void onMethod(PaymentMethod method) {
        if (method == null || method == this.scope.method.get()
                || Boolean.TRUE.equals(this.scope.authorizing.get())) {
            return;
        }
        this.scope.method.set(method);
        this.scope.installments.set(1);
        this.scope.error.set(null);
        enable();
    }

    private void onInstallments(Integer installments) {
        var n = installments == null ? 1 : installments;
        this.scope.installments.set(Math.clamp(n, 1, this.scope.maxInstallments.get()));
    }

    private void onReceived(String typed) {
        enable();
    }

    /** Pays off the turn; the dialog stays, showing the issuer's wait, until the answer. */
    private void onConfirm() {
        var s = this.scope;
        var saleId = s.sale.get();
        var method = s.method.get();
        if (saleId == null || method == null || !Boolean.TRUE.equals(s.canConfirm.get())) {
            return;
        }
        var installments = method == PaymentMethod.CREDIT ? s.installments.get() : 1;
        var amount = s.total.get();
        s.error.set(null);
        s.progress.set(0.0);
        s.authorizing.set(true);
        enable();
        this.payment.start(progress -> {
            try {
                // the issuer's wait is the action's: its reports come as the delivery's own
                return new Outcome(this.app.actions()
                        .run(new PaymentAuthorize()
                                .withSaleId(saleId)
                                .withPayments(new Payments(List.of(new Payment(method, amount, installments)))),
                                progress.from(PosPaymentPresenter::fractionOf))
                        .sale(), null);
            } catch (ApiException refused) {
                return new Outcome(null, refused);
            }
        });
    }

    /** Back to the cart, as it is; not while authorizing. */
    private void onClose() {
        if (!Boolean.TRUE.equals(this.scope.authorizing.get())) {
            new PosKeys(this.app).flipReplacing();
        }
    }

    // :: The payment

    /** How far the issuer got, as the progress bar's fraction. */
    static Double fractionOf(Authorizing authorizing) {
        return authorizing.percent() == null ? 0.0 : authorizing.percent() / 100.0;
    }

    private void progressed(Double progress) {
        this.scope.progress.set(progress);
    }

    private void settled(Outcome outcome) {
        var s = this.scope;
        s.authorizing.set(false);
        if (outcome.refused() != null) {
            var refused = outcome.refused();
            if (!ApiErrorMessages.isTheRequests(refused)) {
                enable();
                throw refused;
            }
            s.error.set(ApiErrorMessages.of(refused));
            enable();
            return;
        }
        showReceipt(outcome.paid()
                .sale()
                .id());
    }

    private void paymentFailed(Exception caught) {
        this.scope.authorizing.set(false);
        enable();
        // unexpected: alerted as an action's failure is
        onActionFailure(caught);
    }

    /** The sale was paid: the point of sale empties its cart, and the receipt opens in place of the dialog. */
    private void showReceipt(long saleId) {
        if (this.owner != null) {
            this.owner.paid(saleId);
        }
        new PosReceiptKeys(this.app).withSale(null)
                .withReceiptSale(saleId)
                .flipReplacing();
    }

    // :: Loading

    private void open(long saleId) {
        this.loadedFor.set(saleId);
        this.scope.loading.set(true);
        this.scope.error.set(null);
        this.load.start(() -> this.app.actions()
                .run(new SaleGet().withSaleId(saleId))
                .sale());
    }

    private void loaded(SaleDetail detail) {
        var s = this.scope;
        var sale = detail.sale();
        if (!Objects.equals(sale.id(), s.sale.get())) {
            return;
        }
        s.loading.set(false);
        if (sale.status() == SaleStatus.PAID) {
            // a reload in the middle of the authorization, or an old address: it was paid already
            showReceipt(sale.id());
            return;
        }
        if (sale.status() != SaleStatus.DRAFT) {
            s.error.set(Messages.posPaymentNotReceivable(sale.id(), statusOf(sale.status())));
            enable();
            return;
        }
        s.total.set(sale.total());
        s.itemCount.set(detail.items()
                .stream()
                .mapToInt(item -> item.quantity())
                .sum());
        s.customerName.set(sale.customerName());
        // a sale below the least installment still has one: the lower bound wins, which Math.clamp refuses
        var most = Math.max(1, Math.min(MAX_INSTALLMENTS, sale.total() / MIN_INSTALLMENT)); // NOSONAR java:S6885
        s.maxInstallments.set(most);
        enable();
    }

    private void loadFailed(Exception caught) {
        this.loadedFor.set(null);
        this.scope.loading.set(false);
        this.scope.error.set(caught instanceof ApiException refused ? ApiErrorMessages.of(refused)
                : PetshopApplication.unexpectedError(caught));
        enable();
    }

    /** What keeps it from being confirmed, and whether it may be. */
    private void enable() {
        var s = this.scope;
        var method = s.method.get();
        var total = s.total.get();
        br.com.wdc.petshop.i18n.Message blocker = null;
        if (!Boolean.TRUE.equals(s.loading.get()) && total > 0) {
            if (method == null) {
                blocker = Messages.posPaymentChooseMethod();
            } else if (method == PaymentMethod.ON_ACCOUNT && s.customerName.get()
                    .isEmpty()) {
                blocker = Messages.posPaymentNeedsCustomer();
            } else if (method == PaymentMethod.CASH) {
                var received = TypedNumbers.cents(s.received.get(), this.app.language());
                if (received == null) {
                    blocker = Messages.posPaymentInformReceived();
                } else if (received < total) {
                    blocker = Messages.posPaymentReceivedLess();
                }
            }
        }
        s.blocker.set(blocker);
        s.canConfirm.set(!s.loading.get() && !s.authorizing.get() && total > 0 && method != null && blocker == null);
    }

    private static br.com.wdc.petshop.i18n.Message statusOf(SaleStatus status) {
        return switch (status) {
        case PAID -> Messages.salesStatusPaid();
        case CANCELLED -> Messages.salesStatusCancelled();
        default -> Messages.salesStatusDraft();
        };
    }
}
