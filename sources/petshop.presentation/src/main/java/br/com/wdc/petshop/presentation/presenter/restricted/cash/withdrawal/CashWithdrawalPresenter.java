package br.com.wdc.petshop.presentation.presenter.restricted.cash.withdrawal;

import java.util.Objects;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.cube.AbstractCubePresenter;
import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.Delivery;
import br.com.wdc.framework.cube.FormChecks;
import br.com.wdc.framework.cube.ScopeSlot;
import br.com.wdc.petshop.api.cash.CashMovementCreate;
import br.com.wdc.petshop.api.cash.CashMovementCreate.NewMovement;
import br.com.wdc.petshop.api.cash.CashStructs.CashMovementKind;
import br.com.wdc.petshop.api.cash.CashStructs.CashSummary;
import br.com.wdc.petshop.i18n.Message;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.i18n.TypedNumbers;
import br.com.wdc.petshop.presentation.ApiErrorMessages;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.TypedText;
import br.com.wdc.petshop.presentation.presenter.restricted.cash.CashKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.cash.CashPresenter;
import br.com.wdc.petshop.presentation.presenter.restricted.cash.TodaysRegister;

/**
 * A withdrawal or a top-up of the unit's register of today, in a dialog over the register's screen: the dialog reads
 * the register itself (an address may open it first). Saved, it tells the screen and closes in place of itself; closed,
 * it tells nobody. The unit switched in the shell takes it back to the register's screen, on the new unit.
 */
public class CashWithdrawalPresenter extends AbstractCubePresenter<PetshopApplication, CashWithdrawalScope> {

    /** The longest note. */
    public static final int MAX_NOTE = 200;

    /** The modal layer, from the level above on each trip: the release takes the dialog away. */
    private ScopeSlot modalSlot;

    private CashPresenter owner;

    /** The unit of the register the dialog is for. */
    private Long unitId;

    /** Today's open register, once it comes. */
    private CashSummary register;

    private final Delivery<java.util.Optional<CashSummary>> load = this.<java.util.Optional<CashSummary>>delivery(
            this::loaded, this::loadFailed);

    /** The amount's check. */
    private final FormChecks<Message> form;

    public CashWithdrawalPresenter(PetshopApplication app) {
        super(app, new CashWithdrawalScope());
        this.form = checksOf(this.scope);
        var s = this.scope;
        s.onKind.bind(this::onKind);
        s.amount.onInput(this::onAmount);
        s.note.onInput(this::onNote);
        s.onSave.bind(this::onSave);
        s.onClose.bind(this::onClose);
    }

    @Override
    public boolean applyParameters(CubeIntent intent, boolean initialization, boolean deepest) {
        var keys = new CashWithdrawalKeys(this.app, intent);
        this.owner = keys.owner();
        var unit = keys.shell()
                .unitId();
        if (initialization) {
            this.unitId = unit;
            this.load.start(() -> java.util.Optional.ofNullable(TodaysRegister.of(this.app, unit)));
        } else if (!Objects.equals(unit, this.unitId)) {
            // the shell switched the unit: this register is the other one's; the register's screen, on the new unit
            this.app.flip(CashKeys.PLACE, intent);
            return false;
        }
        this.modalSlot = keys.modalSlot();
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

    private void onKind(CashMovementKind kind) {
        if (kind != null) {
            this.scope.kind.set(kind);
            enable();
        }
    }

    private void onAmount(String typed) {
        enable();
    }

    private void onNote(String typed) {
        var kept = TypedText.cut(typed, MAX_NOTE);
        if (typed != null && !kept.equals(typed)) {
            this.scope.note.set(kept);
        }
    }

    /** Saved: the screen is told, and the dialog closes in place of itself. */
    private void onSave() {
        var s = this.scope;
        var amount = TypedNumbers.cents(s.amount.get(), this.app.language());
        if (this.register == null || amount == null || !Boolean.TRUE.equals(s.canSave.get())) {
            return;
        }
        s.error.set(null);
        try {
            this.app.actions()
                    .run(new CashMovementCreate()
                            .withRegisterId(this.register.id())
                            .withMovement(new NewMovement(s.kind.get(), amount, s.note.get()
                                    .trim())));
        } catch (ApiException refused) {
            if (!ApiErrorMessages.isTheRequests(refused)) {
                throw refused;
            }
            s.error.set(ApiErrorMessages.of(refused));
            return;
        }
        if (this.owner != null) {
            this.owner.refresh();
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

    /** The amount's check, at once: a withdrawal no larger than the drawer. */
    private FormChecks<Message> checksOf(CashWithdrawalScope s) {
        return this.<Message>formChecks().atOnce(s.amount, typed -> {
            var amount = TypedNumbers.cents(typed, this.app.language());
            var drawer = s.drawer.get();
            return s.kind.get() == CashMovementKind.WITHDRAWAL && amount != null && drawer != null && amount > drawer
                    ? Messages.cashWithdrawalTooBig()
                    : null;
        });
    }

    private void enable() {
        var s = this.scope;
        var amount = TypedNumbers.cents(s.amount.get(), this.app.language());
        var drawer = s.drawer.get();
        var withdrawal = s.kind.get() == CashMovementKind.WITHDRAWAL;
        this.form.check();
        var tooBig = s.amount.error.get() != null;
        Integer after = null;
        if (drawer != null && amount != null && amount > 0) {
            var value = drawer + (withdrawal ? -amount : amount);
            after = value < 0 ? null : value;
        }
        s.after.set(after);
        s.canSave.set(drawer != null && amount != null && amount > 0 && !tooBig);
    }
}
