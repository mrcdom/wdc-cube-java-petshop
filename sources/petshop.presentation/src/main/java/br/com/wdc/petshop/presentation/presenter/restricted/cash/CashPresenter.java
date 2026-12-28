package br.com.wdc.petshop.presentation.presenter.restricted.cash;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.cube.AbstractCubePresenter;
import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.Delivery;
import br.com.wdc.petshop.api.cash.CashRegisterCreate;
import br.com.wdc.petshop.api.cash.CashRegisterCreate.NewRegister;
import br.com.wdc.petshop.api.cash.CashRegisterQuery;
import br.com.wdc.petshop.api.cash.CashStructs;
import br.com.wdc.petshop.api.cash.CashStructs.CashMovementKind;
import br.com.wdc.petshop.api.cash.CashStructs.CashSummary;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.presentation.ApiErrorMessages;
import br.com.wdc.petshop.presentation.MoneyText;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedPresenter;
import br.com.wdc.petshop.presentation.presenter.restricted.Section;
import br.com.wdc.petshop.presentation.presenter.restricted.cash.CashScope.HistoryLine;
import br.com.wdc.petshop.presentation.presenter.restricted.cash.CashScope.MethodLine;
import br.com.wdc.petshop.presentation.presenter.restricted.cash.CashScope.MovementLine;
import br.com.wdc.petshop.presentation.presenter.restricted.cash.CashScope.RegisterStatus;
import br.com.wdc.petshop.presentation.presenter.restricted.cash.closing.CashClosingKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.cash.withdrawal.CashWithdrawalKeys;

/**
 * The cash register of the unit being worked in: the register of the day in the address (today when none) — opened,
 * moved and closed by a manager or a cashier, today — and the history of the last 30 days. The withdrawal and the
 * closing are dialogs over it, which tell it of a change ({@link #refresh}).
 */
public class CashPresenter extends AbstractCubePresenter<PetshopApplication, CashScope> {

    private RestrictedPresenter shell;

    /** The unit and the day of the register at hand (or on its way); {@code null} after a failure. */
    private String loadedFor;

    private record Loaded(String signature, CashSummary day, List<CashSummary> history) {
    }

    private final Delivery<Loaded> load = this.<Loaded>delivery(this::loaded, this::loadFailed);

    public CashPresenter(PetshopApplication app) {
        super(app, new CashScope());
        var s = this.scope;
        s.onSelectDate.bind(this::onSelectDate);
        s.onToday.bind(this::onToday);
        s.onSyncOpening.bind(this::onSyncOpening);
        s.onOpenRegister.bind(this::onOpenRegister);
        s.onMovement.bind(this::onMovement);
        s.onCloseRegister.bind(this::onCloseRegister);
        s.onRetry.bind(this::onRetry);
    }

    @Override
    public boolean applyParameters(CubeIntent intent, boolean initialization, boolean deepest) {
        var keys = new CashKeys(this.app, intent);
        this.shell = keys.shell();
        if (!this.shell.allowEntry(Section.CASH, intent)) {
            return false;
        }
        if (initialization) {
            var profile = this.app.getProfile();
            this.scope.canOperate.set(profile != null && CashStructs.OPERATORS.contains(profile.profile()));
        }
        // the clock read on every trip: after midnight, the next one shows the new day
        var today = LocalDate.now();
        this.scope.today.set(today.toString());
        var date = keys.date();
        this.scope.day.set((date == null ? today : date).toString());
        keys.showInParent(this.scope);
        if (!deepest) {
            keys.withOwner(this);
        }
        // the same day (back from a dialog): nothing to fetch
        if (!signature().equals(this.loadedFor)) {
            reload();
        }
        return true;
    }

    @Override
    public void publishParameters(CubeIntent intent) {
        var day = this.scope.day.get();
        new CashKeys(this.app, intent).withDate(day.isEmpty() || day.equals(this.scope.today.get()) ? null
                : LocalDate.parse(day));
    }

    /** A dialog changed the register (a withdrawal, the closing): it is read again. */
    public void refresh() {
        reload();
    }

    /** The unit being worked in. */
    public Long unitId() {
        return this.shell == null ? null : this.shell.unitId();
    }

    // :: Events

    private void onSelectDate(String text) {
        LocalDate date;
        try {
            date = text == null ? null : LocalDate.parse(text);
        } catch (DateTimeParseException wrong) {
            return;
        }
        var today = LocalDate.parse(this.scope.today.get());
        if (date == null || date.isAfter(today) || date.toString()
                .equals(this.scope.day.get())) {
            return;
        }
        this.scope.day.set(date.toString());
        reload();
    }

    private void onToday() {
        onSelectDate(this.scope.today.get());
    }

    private void onSyncOpening(String typed) {
        this.scope.openingText.setSilently(typed == null ? "" : typed);
    }

    private void onOpenRegister() {
        var s = this.scope;
        if (!canOpen()) {
            return;
        }
        var opening = MoneyText.centsOf(s.openingText.get());
        if (opening == null) {
            s.openError.set(Messages.cashOpeningRequired());
            return;
        }
        s.openError.set(null);
        try {
            this.app.actions()
                    .run(new CashRegisterCreate().withRegister(new NewRegister(unitId(), opening)));
        } catch (ApiException refused) {
            if (!ApiErrorMessages.isTheRequests(refused)) {
                throw refused;
            }
            s.openError.set(ApiErrorMessages.of(refused));
            return;
        }
        reload();
    }

    private void onMovement() {
        if (canMove()) {
            new CashWithdrawalKeys(this.app).flip();
        }
    }

    private void onCloseRegister() {
        if (canMove()) {
            new CashClosingKeys(this.app).flip();
        }
    }

    private void onRetry() {
        reload();
    }

    private boolean isToday() {
        return this.scope.day.get()
                .equals(this.scope.today.get());
    }

    private boolean canOpen() {
        var s = this.scope;
        return s.canOperate.get() && isToday() && s.status.get() == RegisterStatus.NO_REGISTER && !s.loading.get() && !s.error
                .isSet();
    }

    private boolean canMove() {
        return this.scope.canOperate.get() && isToday() && this.scope.status.get() == RegisterStatus.OPEN;
    }

    // :: Loading

    private String signature() {
        return unitId() + ":" + this.scope.day.get();
    }

    private void reload() {
        var signature = signature();
        var unitId = unitId();
        var day = this.scope.day.get();
        this.loadedFor = signature;
        this.scope.loading.set(true);
        this.scope.error.clear();
        this.load.start(() -> {
            var actions = this.app.actions();
            var history = actions.run(new CashRegisterQuery().withUnitId(unitId))
                    .registers();
            var ofDay = actions.run(new CashRegisterQuery().withUnitId(unitId)
                    .withDate(day))
                    .registers();
            return new Loaded(signature, ofDay.isEmpty() ? null : ofDay.get(0), history);
        });
    }

    private void loaded(Loaded loaded) {
        if (!Objects.equals(loaded.signature(), signature())) {
            return;
        }
        var s = this.scope;
        var register = loaded.day();
        s.loading.set(false);
        s.status.set(register == null ? RegisterStatus.NO_REGISTER
                : register.closing() == null ? RegisterStatus.OPEN : RegisterStatus.CLOSED);
        s.opening.set(register == null ? 0 : register.opening());
        s.cashSales.set(register == null ? 0 : register.cashSales());
        s.topUps.set(register == null ? 0 : totalOf(register, CashMovementKind.TOP_UP));
        s.withdrawals.set(register == null ? 0 : totalOf(register, CashMovementKind.WITHDRAWAL));
        s.expected.set(register == null ? 0 : register.expected());
        s.closing.set(register == null ? null : register.closing());
        s.difference.set(register == null ? null : register.difference());
        s.saleCount.set(register == null ? 0 : register.saleCount());
        s.methods.set(register == null ? List.of() : methodsOf(register));
        s.movements.set(register == null ? List.of() : movementsOf(register));
        s.history.set(loaded.history()
                .stream()
                .map(each -> new HistoryLine(each.date(), each.closing() == null, each.saleCount(), each.opening(),
                        each.expected(), each.closing(), each.difference()))
                .toList());
    }

    private void loadFailed(Exception caught) {
        this.loadedFor = null;
        this.scope.loading.set(false);
        this.scope.error.set(1, caught instanceof ApiException refused ? ApiErrorMessages.of(refused)
                : PetshopApplication.unexpectedError(caught));
    }

    // :: The lines

    /** The sum of a register's movements of {@code kind}. */
    public static int totalOf(CashSummary register, CashMovementKind kind) {
        return register.movements()
                .stream()
                .filter(movement -> movement.kind()
                        .equals(kind))
                .mapToInt(movement -> movement.amount())
                .sum();
    }

    /** What each method brought in. */
    public static List<MethodLine> methodsOf(CashSummary register) {
        return register.byMethod()
                .stream()
                .map(total -> new MethodLine(total.method(), total.amount()))
                .toList();
    }

    /** The movements, the newest first; a withdrawal's amount negative. */
    static List<MovementLine> movementsOf(CashSummary register) {
        var lines = new ArrayList<MovementLine>();
        var movements = register.movements();
        for (var i = movements.size() - 1; i >= 0; i--) {
            var movement = movements.get(i);
            lines.add(new MovementLine(String.valueOf(i), movement.at(), movement.kind(), movement
                    .kind() == CashMovementKind.WITHDRAWAL ? -movement.amount() : movement.amount(), movement.note()));
        }
        return List.copyOf(lines);
    }
}
