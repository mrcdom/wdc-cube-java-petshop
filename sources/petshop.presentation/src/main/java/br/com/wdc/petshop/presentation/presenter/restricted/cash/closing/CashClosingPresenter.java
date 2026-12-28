package br.com.wdc.petshop.presentation.presenter.restricted.cash.closing;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.cube.AbstractCubePresenter;
import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.Delivery;
import br.com.wdc.framework.cube.ScopeSlot;
import br.com.wdc.petshop.api.cash.CashRegisterClose;
import br.com.wdc.petshop.api.cash.CashRegisterClose.Closing;
import br.com.wdc.petshop.api.cash.CashStructs;
import br.com.wdc.petshop.api.cash.CashStructs.CashSummary;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.presentation.ApiErrorMessages;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.RootKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.cash.CashKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.cash.CashPresenter;
import br.com.wdc.petshop.presentation.presenter.restricted.cash.TodaysRegister;

/**
 * The closing of the unit's register of today, in a dialog over the register's screen; the step goes to the address.
 * The count is the user's, kept on their client for the session (by register): a reload in the middle keeps what was
 * counted, and an address sent to someone else carries nobody's count. Closed, it tells the screen and closes in place
 * of itself; with draft sales on the day the server warns, and it closes only when the user asks to anyway.
 */
public class CashClosingPresenter extends AbstractCubePresenter<PetshopApplication, CashClosingScope> {

    /** The bills and coins, in cents, the largest first. */
    public static final List<Integer> DENOMINATIONS = List.of(20_000, 10_000, 5_000, 2_000, 1_000, 500, 200, 100, 50,
            25, 10, 5);

    /** The most of a bill or coin. */
    public static final int MAX_COUNT = 9_999;

    /** The modal layer, from the level above on each trip: the release takes the dialog away. */
    private ScopeSlot modalSlot;

    private CashPresenter screen;

    /** The unit of the register the dialog is for. */
    private Long unitId;

    /** Today's open register, once it comes. */
    private CashSummary register;

    private final Delivery<java.util.Optional<CashSummary>> load = this.<java.util.Optional<CashSummary>>delivery(
            this::loaded, this::loadFailed);

    public CashClosingPresenter(PetshopApplication app) {
        super(app, new CashClosingScope());
        var s = this.scope;
        s.onGoStep.bind(this::onGoStep);
        s.onCount.bind(this::onCount);
        s.onAcknowledge.bind(this::onAcknowledge);
        s.onForce.bind(this::onForce);
        s.onClear.bind(this::onClear);
        s.onConfirm.bind(this::onConfirm);
        s.onClose.bind(this::onClose);
    }

    /** No bill and no coin. */
    public static List<Integer> noCounts() {
        return Collections.nCopies(DENOMINATIONS.size(), 0);
    }

    @Override
    public boolean applyParameters(CubeIntent intent, boolean initialization, boolean deepest) {
        var keys = new CashClosingKeys(this.app, intent);
        this.screen = keys.screen();
        var unit = new RestrictedKeys(this.app, intent).owner()
                .unitId();
        if (initialization) {
            this.unitId = unit;
            this.scope.loading.set(true);
            this.load.start(() -> java.util.Optional.ofNullable(TodaysRegister.of(this.app, unit)));
        } else if (!Objects.equals(unit, this.unitId)) {
            // the shell switched the unit: this register is the other one's; the register's screen, on the new unit
            this.app.flip(CashKeys.PLACE, intent);
            return false;
        }
        this.scope.step.set(keys.step());
        this.modalSlot = new RootKeys(this.app, intent).modalSlot();
        this.modalSlot.setScope(this.scope);
        return true;
    }

    @Override
    public void publishParameters(CubeIntent intent) {
        new CashClosingKeys(this.app, intent).withStep(this.scope.step.get());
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

    /** Another step; past the discrepancy, once it is acknowledged (or there is none). */
    private void onGoStep(Integer step) {
        var s = this.scope;
        var target = Math.min(Math.max(1, step == null ? 1 : step), CashClosingKeys.STEPS);
        if (target == s.step.get()) {
            return;
        }
        if (target > 3 && s.difference.get() != 0 && !s.acknowledged.get()) {
            s.stepError.set(Messages.cashClosingAckFirst());
            s.step.set(3);
            return;
        }
        s.stepError.set(null);
        s.step.set(target);
    }

    private void onCount(Integer index, String typed) {
        if (index == null || index < 0 || index >= DENOMINATIONS.size()) {
            return;
        }
        var digits = typed == null ? "" : typed.replaceAll("\\D", "");
        var count = digits.isEmpty() ? 0 : (int) Math.min(Long.parseLong(digits.length() > 6 ? digits.substring(0, 6)
                : digits), MAX_COUNT);
        var counts = new ArrayList<>(this.scope.counts.get());
        if (counts.get(index) == count) {
            return;
        }
        counts.set(index, count);
        showCounts(List.copyOf(counts));
        store();
    }

    private void onAcknowledge(Boolean acknowledged) {
        this.scope.acknowledged.set(Boolean.TRUE.equals(acknowledged));
        if (Boolean.TRUE.equals(acknowledged)) {
            this.scope.stepError.set(null);
        }
        enable();
    }

    private void onForce(Boolean force) {
        this.scope.force.set(Boolean.TRUE.equals(force));
    }

    private void onClear() {
        this.scope.acknowledged.set(false);
        showCounts(noCounts());
        if (this.register != null) {
            this.app.clientSessionStore()
                    .remove(keyOf(this.register.id()));
        }
    }

    /** Closed: the count is forgotten, the screen told, and the dialog closes in place of itself. */
    private void onConfirm() {
        var s = this.scope;
        if (this.register == null || !Boolean.TRUE.equals(s.canConfirm.get()) || s.draftsWarning.get() != null && !s
                .force.get()) {
            return;
        }
        s.error.set(null);
        try {
            this.app.actions()
                    .run(new CashRegisterClose().withRegisterId(this.register.id())
                            .withClosing(new Closing(s.counted.get(), s.force.get())));
        } catch (ApiException refused) {
            if (!ApiErrorMessages.isTheRequests(refused)) {
                throw refused;
            }
            // the day's drafts: the server asks to be forced; by its code, not its words
            if (refused.is(CashStructs.Error.DRAFT_SALES)) {
                s.draftsWarning.set(ApiErrorMessages.of(refused));
            } else {
                s.error.set(ApiErrorMessages.of(refused));
            }
            return;
        }
        this.app.clientSessionStore()
                .remove(keyOf(this.register.id()));
        if (this.screen != null) {
            this.screen.refresh();
        }
        new CashKeys(this.app).flipReplacing();
    }

    /** Back to the register, as it is: nothing changed, nobody told; the count stays kept. */
    private void onClose() {
        new CashKeys(this.app).flipReplacing();
    }

    // :: Loading and counting

    private void loaded(java.util.Optional<CashSummary> found) {
        var s = this.scope;
        s.loading.set(false);
        this.register = found.orElse(null);
        if (this.register == null) {
            s.error.set(Messages.cashClosingNoRegister());
            enable();
            return;
        }
        var register = this.register;
        s.opening.set(register.opening());
        s.cashSales.set(register.cashSales());
        s.topUps.set(CashPresenter.totalOf(register, "TOP_UP"));
        s.withdrawals.set(CashPresenter.totalOf(register, "WITHDRAWAL"));
        s.expected.set(register.expected());
        s.methods.set(CashPresenter.methodsOf(register));
        showCounts(restored(this.app.clientSessionStore()
                .get(keyOf(register.id()))));
    }

    private void loadFailed(Exception caught) {
        this.scope.loading.set(false);
        this.scope.error.set(caught instanceof ApiException refused ? ApiErrorMessages.of(refused)
                : PetshopApplication.unexpectedError(caught));
        enable();
    }

    private void showCounts(List<Integer> counts) {
        var s = this.scope;
        s.counts.set(counts);
        var counted = 0;
        for (var i = 0; i < DENOMINATIONS.size(); i++) {
            counted += DENOMINATIONS.get(i) * counts.get(i);
        }
        s.counted.set(counted);
        s.difference.set(counted - s.expected.get());
        enable();
    }

    private void enable() {
        var s = this.scope;
        s.canConfirm.set(!s.loading.get() && s.error.get() == null && this.register != null && (s.difference
                .get() == 0 || s.acknowledged.get()));
    }

    /** Keeps the count on the client, for the session. */
    private void store() {
        if (this.register != null) {
            this.app.clientSessionStore()
                    .set(keyOf(this.register.id()), String.join(",", this.scope.counts.get()
                            .stream()
                            .map(String::valueOf)
                            .toList()));
        }
    }

    private static String keyOf(long registerId) {
        return "petshop.cash.count." + registerId;
    }

    /** The count kept, checked: it is the client's, and may hold anything. */
    static List<Integer> restored(String kept) {
        var counts = new ArrayList<>(noCounts());
        if (kept == null) {
            return List.copyOf(counts);
        }
        var parts = kept.split(",");
        for (var i = 0; i < Math.min(parts.length, counts.size()); i++) {
            try {
                var count = Integer.parseInt(parts[i].trim());
                counts.set(i, count >= 0 ? Math.min(count, MAX_COUNT) : 0);
            } catch (NumberFormatException wrong) {
                counts.set(i, 0);
            }
        }
        return List.copyOf(counts);
    }
}
