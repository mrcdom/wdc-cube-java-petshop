package br.com.wdc.petshop.presentation.presenter.restricted.cash.withdrawal;

import java.util.Objects;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.cube.AbstractCubePresenter;
import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.Delivery;
import br.com.wdc.framework.cube.ScopeSlot;
import br.com.wdc.petshop.api.cash.CashMovementCreate;
import br.com.wdc.petshop.api.cash.CashMovementCreate.NewMovement;
import br.com.wdc.petshop.api.cash.CashStructs;
import br.com.wdc.petshop.api.cash.CashStructs.CashSummary;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.presentation.ApiErrorMessages;
import br.com.wdc.petshop.presentation.MoneyText;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.RootKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.cash.CashKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.cash.CashPresenter;
import br.com.wdc.petshop.presentation.presenter.restricted.cash.TodaysRegister;

/**
 * A withdrawal or a top-up of the unit's register of today, in a dialog over the register's screen: the dialog reads
 * the register itself (an address may open it first). Saved, it tells the screen and closes in place of itself;
 * closed, it tells nobody. The unit switched in the shell takes it back to the register's screen, on the new unit.
 */
public class CashWithdrawalPresenter extends AbstractCubePresenter<PetshopApplication, CashWithdrawalScope> {

    /** The longest note. */
    public static final int MAX_NOTE = 200;

    /** The modal layer, from the level above on each trip: the release takes the dialog away. */
    private ScopeSlot modalSlot;

    private CashPresenter screen;

    /** The unit of the register the dialog is for. */
    private Long unitId;

    /** Today's open register, once it comes. */
    private CashSummary register;

    private final Delivery<java.util.Optional<CashSummary>> load = this.<java.util.Optional<CashSummary>>delivery(
            this::loaded, this::loadFailed);

    public CashWithdrawalPresenter(PetshopApplication app) {
        super(app, new CashWithdrawalScope());
        var s = this.scope;
        s.onKind.bind(this::onKind);
        s.onSyncAmount.bind(this::onSyncAmount);
        s.onSyncNote.bind(this::onSyncNote);
        s.onSave.bind(this::onSave);
        s.onClose.bind(this::onClose);
    }

    @Override
    public boolean applyParameters(CubeIntent intent, boolean initialization, boolean deepest) {
        var keys = new CashWithdrawalKeys(this.app, intent);
        this.screen = keys.screen();
        var unit = new RestrictedKeys(this.app, intent).owner()
                .unitId();
        if (initialization) {
            this.unitId = unit;
            this.load.start(() -> java.util.Optional.ofNullable(TodaysRegister.of(this.app, unit)));
        } else if (!Objects.equals(unit, this.unitId)) {
            // the shell switched the unit: this register is the other one's; the register's screen, on the new unit
            this.app.flip(CashKeys.PLACE, intent);
            return false;
        }
        this.modalSlot = new RootKeys(this.app, intent).modalSlot();
        this.modalSlot.setScope(this.scope);
        return true;
    }

    /** Only while the layer still shows this dialog: from one dialog to another, the next one holds it already. */
    @Override
    public void release() {
        if (this.modalSlot != null && this.app.getRootScope().modal.get() == this.scope) {
            this.modalSlot.setScope(null);
        }
        super.release();
    }

    private void onKind(String kind) {
        if (kind != null && CashStructs.MOVEMENT_KINDS.contains(kind)) {
            this.scope.kind.set(kind);
            enable();
        }
    }

    private void onSyncAmount(String typed) {
        this.scope.amount.setSilently(typed == null ? "" : typed);
        enable();
    }

    private void onSyncNote(String typed) {
        var text = typed == null ? "" : typed;
        if (text.length() > MAX_NOTE) {
            this.scope.note.set(text.substring(0, MAX_NOTE));
        } else {
            this.scope.note.setSilently(text);
        }
    }

    /** Saved: the screen is told, and the dialog closes in place of itself. */
    private void onSave() {
        var s = this.scope;
        var amount = MoneyText.centsOf(s.amount.get());
        if (this.register == null || amount == null || !Boolean.TRUE.equals(s.canSave.get())) {
            return;
        }
        s.error.set(null);
        try {
            this.app.actions()
                    .run(new CashMovementCreate().withRegisterId(this.register.id())
                            .withMovement(new NewMovement(s.kind.get(), amount, s.note.get()
                                    .trim())));
        } catch (ApiException refused) {
            if (!ApiErrorMessages.isTheRequests(refused)) {
                throw refused;
            }
            s.error.set(ApiErrorMessages.of(refused));
            return;
        }
        if (this.screen != null) {
            this.screen.refresh();
        }
        new CashKeys(this.app).flipReplacing();
    }

    /** Back to the register, as it is: nothing changed, nobody told. */
    private void onClose() {
        new CashKeys(this.app).flipReplacing();
    }

    private void loaded(java.util.Optional<CashSummary> register) {
        this.register = register.orElse(null);
        this.scope.drawer.set(this.register == null ? null : this.register.expected());
        if (this.register == null) {
            this.scope.error.set(Messages.cashWithdrawalNoRegister());
        }
        enable();
    }

    private void loadFailed(Exception caught) {
        this.scope.error.set(caught instanceof ApiException refused ? ApiErrorMessages.of(refused)
                : PetshopApplication.unexpectedError(caught));
    }

    private void enable() {
        var s = this.scope;
        var amount = MoneyText.centsOf(s.amount.get());
        var drawer = s.drawer.get();
        var withdrawal = "WITHDRAWAL".equals(s.kind.get());
        var tooBig = withdrawal && amount != null && drawer != null && amount > drawer;
        s.amountError.set(tooBig ? Messages.cashWithdrawalTooBig() : null);
        Integer after = null;
        if (drawer != null && amount != null && amount > 0) {
            var value = drawer + (withdrawal ? -amount : amount);
            after = value < 0 ? null : value;
        }
        s.after.set(after);
        s.canSave.set(drawer != null && amount != null && amount > 0 && !tooBig);
    }
}
