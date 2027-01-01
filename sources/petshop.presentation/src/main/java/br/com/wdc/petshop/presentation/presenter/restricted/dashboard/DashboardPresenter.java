package br.com.wdc.petshop.presentation.presenter.restricted.dashboard;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.cube.AbstractCubePresenter;
import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.Delivery;
import br.com.wdc.framework.cube.PresenterBase;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.api.report.DashboardGet;
import br.com.wdc.petshop.api.report.DashboardGet.Dashboard;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.presentation.ApiErrorMessages;
import br.com.wdc.petshop.presentation.IsoTimes;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.component.periodpicker.Period;
import br.com.wdc.petshop.presentation.component.periodpicker.PeriodPickerPresenter;
import br.com.wdc.petshop.presentation.presenter.restricted.Section;

/**
 * The dashboard: the cards the reader stacked (which ones and their order in the address, so a link opens the same),
 * the period picker, and the figures, in one request, handed to each card. A card added after the figures came shows
 * them at once.
 */
public class DashboardPresenter extends AbstractCubePresenter<PetshopApplication, DashboardScope> {

    private final PeriodPickerPresenter picker;

    /** The live cards, in order. */
    private final Prop<List<DashboardCard<?>>> stack = state("stack", List.of());

    private final Prop<Period> period = state("period", DashboardKeys.DEFAULT_PERIOD);

    private final Prop<Long> unitId = state("unitId");

    /** What the figures at hand (or on their way) are for: the unit, the period and the day. */
    private final Prop<String> loadedFor = state("loadedFor");

    private Dashboard data;

    private record Loaded(String signature, Dashboard data) {
    }

    private final Delivery<Loaded> load = this.<Loaded>delivery(this::loaded, this::failed);

    public DashboardPresenter(PetshopApplication app) {
        super(app, new DashboardScope());
        this.picker = new PeriodPickerPresenter(this, this::onPeriod);
        var s = this.scope;
        s.periodPicker.set(this.picker.scope);
        s.onAddCard.bind(this::onAddCard);
        s.onResetCards.bind(this::onResetCards);
        s.onRetry.bind(this::onRetry);
    }

    @Override
    public boolean applyParameters(CubeIntent intent, boolean initialization, boolean deepest) {
        var keys = new DashboardKeys(this.app, intent);
        var shell = keys.shell();
        if (!shell.allowEntry(Section.DASHBOARD, intent)) {
            return false;
        }
        this.unitId.set(shell.unitId());
        this.period.set(keys.period());
        this.picker.show(this.period.get());
        arrange(keys.cards());
        keys.showInParent(this.scope);
        // passing through is not loading again: only another unit, period or day
        if (!signature().equals(this.loadedFor.get())) {
            reload();
        }
        return true;
    }

    @Override
    public void publishParameters(CubeIntent intent) {
        new DashboardKeys(this.app, intent).withPeriod(this.period.get())
                .withCards(ids());
    }

    // :: Events

    private void onResetCards() {
        arrange(DashboardKeys.CARDS);
    }

    private void onRetry() {
        reload();
    }

    private void onPeriod(Period period) {
        this.period.set(period);
        this.picker.show(period);
        reload();
    }

    private void onAddCard(DashboardCardKind id) {
        if (id != null && !ids().contains(id)) {
            var wanted = new ArrayList<>(ids());
            wanted.add(id);
            arrange(wanted);
        }
    }

    /** A card a place up (-1) or down (+1). */
    void move(DashboardCardKind id, int delta) {
        var ids = new ArrayList<>(ids());
        var from = ids.indexOf(id);
        var to = from + delta;
        if (from < 0 || to < 0 || to >= ids.size()) {
            return;
        }
        ids.set(from, ids.get(to));
        ids.set(to, id);
        arrange(ids);
    }

    void remove(DashboardCardKind id) {
        arrange(ids().stream()
                .filter(other -> other != id)
                .toList());
    }

    // :: The stack

    private List<DashboardCardKind> ids() {
        return this.stack.get()
                .stream()
                .map(card -> card.id)
                .toList();
    }

    /** Keeps those that stay, makes those that come, releases those that leave. */
    private void arrange(List<DashboardCardKind> wanted) {
        var next = new ArrayList<DashboardCard<?>>();
        for (var id : wanted) {
            var card = this.stack.get()
                    .stream()
                    .filter(each -> each.id == id && !each.isReleased())
                    .findFirst()
                    .orElse(null);
            if (card == null) {
                card = DashboardCard.of(id, this);
                if (this.data != null && signature().equals(this.loadedFor.get())) {
                    card.show(this.data, this.period.get());
                }
            }
            next.add(card);
        }
        for (var card : this.stack.get()) {
            if (!next.contains(card)) {
                releaseChild(card);
            }
        }
        this.stack.set(List.copyOf(next));
        for (var i = 0; i < next.size(); i++) {
            next.get(i).frame.first()
                    .set(i == 0);
            next.get(i).frame.last()
                    .set(i == next.size() - 1);
        }
        var s = this.scope;
        s.cards.set(next.stream()
                .<Scope>map(PresenterBase::scope)
                .toList());
        s.hidden.set(Arrays.stream(DashboardCardKind.values())
                .filter(id -> !wanted.contains(id))
                .toList());
        s.isDefault.set(wanted.equals(DashboardKeys.CARDS));
    }

    // :: Loading

    private String signature() {
        return this.unitId.get() + "|" + this.period.get()
                .code() + "|" + this.app.today();
    }

    private void reload() {
        var signature = signature();
        this.loadedFor.set(signature);
        this.scope.loading.set(true);
        var askedUnit = this.unitId.get();
        var askedPeriod = this.period.get();
        this.load.start(() -> new Loaded(signature, this.app.actions()
                .run(new DashboardGet()
                        .withUnitId(askedUnit)
                        .withPeriod(askedPeriod.report()))
                .dashboard()));
    }

    private void loaded(Loaded loaded) {
        if (!Objects.equals(loaded.signature(), this.loadedFor.get())) {
            return;
        }
        this.data = loaded.data();
        var s = this.scope;
        s.loading.set(false);
        s.error.clear();
        s.date.set(IsoTimes.day(loaded.data()
                .date()));
        this.stack.get()
                .forEach(card -> card.show(loaded.data(), this.period.get()));
    }

    private void failed(Exception caught) {
        this.loadedFor.set(null);
        this.scope.loading.set(false);
        this.scope.error.set(1, caught instanceof ApiException refused ? ApiErrorMessages.of(refused)
                : Messages.dashboardLoadFailed());
    }
}
