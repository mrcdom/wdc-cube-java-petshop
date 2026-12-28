package br.com.wdc.petshop.presentation.presenter.restricted.pos.payment;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.cube.AbstractCubePresenter;
import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.Delivery;
import br.com.wdc.framework.cube.ScopeSlot;
import br.com.wdc.petshop.api.sale.PaymentAuthorize;
import br.com.wdc.petshop.api.sale.PaymentAuthorize.Payments;
import br.com.wdc.petshop.api.sale.SaleGet;
import br.com.wdc.petshop.api.sale.SaleStructs;
import br.com.wdc.petshop.api.sale.SaleStructs.Payment;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleDetail;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.presentation.ApiErrorMessages;
import br.com.wdc.petshop.presentation.MoneyText;
import br.com.wdc.petshop.presentation.Pace;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.RootKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.pos.PosKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.pos.PosPresenter;

import br.com.wdc.petshop.presentation.presenter.restricted.pos.receipt.PosReceiptKeys;

/**
 * The payment of the point of sale's draft, in a dialog over the cart; the method goes to the address. Confirming runs
 * the payment off the turn: the server decides it at once (paid, or the card declined), then the dialog shows the
 * issuer's wait, the demo's (pet shop D39), its progress coming to the scope as it goes; paid, the receipt opens in place
 * of the dialog. A reload with the sale paid opens the receipt too; a card declined stays here, the cart as it was.
 */
public class PosPaymentPresenter extends AbstractCubePresenter<PetshopApplication, PosPaymentScope> {

    /** The most installments on credit. */
    public static final int MAX_INSTALLMENTS = 12;

    /** The smallest installment, in cents. */
    public static final int MIN_INSTALLMENT = 1000;

    /** How often the wait reports, in milliseconds. */
    static final int STEP = 100;

    /** The modal layer, from the level above on each trip: the release takes the dialog away. */
    private ScopeSlot modalSlot;

    private PosPresenter screen;

    /** The sale at hand (or on its way); {@code null} after a failure. */
    private Long loadedFor;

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
        s.methods.set(SaleStructs.METHODS);
        s.onMethod.bind(this::onMethod);
        s.onInstallments.bind(this::onInstallments);
        s.onSyncReceived.bind(this::onSyncReceived);
        s.onConfirm.bind(this::onConfirm);
        s.onClose.bind(this::onClose);
    }

    @Override
    public boolean applyParameters(CubeIntent intent, boolean initialization, boolean deepest) {
        var keys = new PosPaymentKeys(this.app, intent);
        this.screen = keys.screen();
        var saleId = keys.sale();
        this.scope.sale.set(saleId);
        this.scope.method.set(keys.method());
        if (saleId == null) {
            this.loadedFor = null;
            this.scope.error.set(Messages.posPaymentNoSale());
        } else if (!saleId.equals(this.loadedFor)) {
            open(saleId);
        }
        enable();
        this.modalSlot = new RootKeys(this.app, intent).modalSlot();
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

    private void onMethod(String method) {
        if (method == null || !SaleStructs.METHODS.contains(method) || method.equals(this.scope.method.get())
                || this.scope.authorizing.get()) {
            return;
        }
        this.scope.method.set(method);
        this.scope.installments.set(1);
        this.scope.error.set(null);
        enable();
    }

    private void onInstallments(Integer installments) {
        var n = installments == null ? 1 : installments;
        this.scope.installments.set(Math.min(Math.max(1, n), this.scope.maxInstallments.get()));
    }

    private void onSyncReceived(String typed) {
        this.scope.received.setSilently(typed == null ? "" : typed);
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
        var installments = "CREDIT".equals(method) ? s.installments.get() : 1;
        var amount = s.total.get();
        var card = "CREDIT".equals(method) || "DEBIT".equals(method);
        s.error.set(null);
        s.progress.set(0.0);
        s.authorizing.set(true);
        enable();
        this.payment.start(progress -> {
            Outcome outcome;
            try {
                outcome = new Outcome(this.app.actions()
                        .run(new PaymentAuthorize().withSaleId(saleId)
                                .withPayments(new Payments(List.of(new Payment(method, amount, installments)))))
                        .sale(), null);
            } catch (ApiException refused) {
                outcome = new Outcome(null, refused);
            }
            // the issuer's wait, the demo's: a card takes a while, anything else a moment
            var duration = Pace.millis(card ? 1800 + ThreadLocalRandom.current()
                    .nextInt(1700) : 500);
            for (var elapsed = 0L; elapsed < duration && progress.wanted(); elapsed += STEP) {
                progress.report(Math.min(1.0, (double) elapsed / duration));
                Thread.sleep(Math.min(STEP, duration - elapsed));
            }
            progress.report(1.0);
            return outcome;
        });
    }

    /** Back to the cart, as it is; not while authorizing. */
    private void onClose() {
        if (!Boolean.TRUE.equals(this.scope.authorizing.get())) {
            new PosKeys(this.app).flipReplacing();
        }
    }

    // :: The payment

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

    private void paymentFailed(Exception caught) throws Exception {
        this.scope.authorizing.set(false);
        enable();
        throw caught;
    }

    /** The sale was paid: the point of sale empties its cart, and the receipt opens in place of the dialog. */
    private void showReceipt(long saleId) {
        if (this.screen != null) {
            this.screen.paid(saleId);
        }
        new PosReceiptKeys(this.app).withSale(null)
                .withReceiptSale(saleId)
                .flipReplacing();
    }

    // :: Loading

    private void open(long saleId) {
        this.loadedFor = saleId;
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
        if ("PAID".equals(sale.status())) {
            // a reload in the middle of the authorization, or an old address: it was paid already
            showReceipt(sale.id());
            return;
        }
        if (!"DRAFT".equals(sale.status())) {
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
        s.maxInstallments.set(Math.max(1, Math.min(MAX_INSTALLMENTS, sale.total() / MIN_INSTALLMENT)));
        enable();
    }

    private void loadFailed(Exception caught) {
        this.loadedFor = null;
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
        if (!s.loading.get() && total > 0) {
            if (method == null) {
                blocker = Messages.posPaymentChooseMethod();
            } else if ("ON_ACCOUNT".equals(method) && s.customerName.get()
                    .isEmpty()) {
                blocker = Messages.posPaymentNeedsCustomer();
            } else if ("CASH".equals(method)) {
                var received = MoneyText.centsOf(s.received.get());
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

    private static br.com.wdc.petshop.i18n.Message statusOf(String status) {
        return switch (status) {
        case "PAID" -> Messages.salesStatusPaid();
        case "CANCELLED" -> Messages.salesStatusCancelled();
        default -> Messages.salesStatusDraft();
        };
    }
}
