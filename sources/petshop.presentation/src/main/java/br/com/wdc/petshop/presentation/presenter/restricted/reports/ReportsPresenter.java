package br.com.wdc.petshop.presentation.presenter.restricted.reports;

import br.com.wdc.framework.cube.AbstractCubePresenter;
import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.component.periodpicker.Period;
import br.com.wdc.petshop.presentation.component.periodpicker.PeriodPickerPresenter;
import br.com.wdc.petshop.presentation.presenter.restricted.Section;
import br.com.wdc.petshop.presentation.presenter.restricted.stock.StockPresenter;

/**
 * The reports: a tab per report, children of this screen, one alive at a time. The tab and the period are this screen's
 * parameters; each tab's are its own, written while it is the one on show (a link opens the tab as it was). Switching
 * the tab makes no new place: the screen's state and its address.
 */
public class ReportsPresenter extends AbstractCubePresenter<PetshopApplication, ReportsScope> {

    private final PeriodPickerPresenter picker;

    private final Prop<ReportTabPresenter<?, ?>> tab = state("tab");

    private final Prop<Period> period = state("period", ReportsKeys.DEFAULT_PERIOD);

    private final Prop<Long> unitId = state("unitId");

    public ReportsPresenter(PetshopApplication app) {
        super(app, new ReportsScope());
        this.picker = new PeriodPickerPresenter(this, this::onPeriod);
        this.scope.periodPicker.set(this.picker.scope);
        this.scope.onSelectTab.bind(this::onSelectTab);
    }

    @Override
    public boolean applyParameters(CubeIntent intent, boolean initialization, boolean deepest) {
        var keys = new ReportsKeys(this.app, intent);
        var shell = keys.shell();
        if (!shell.allowEntry(Section.REPORTS, intent)) {
            return false;
        }
        this.unitId.set(shell.unitId());
        this.scope.unitName.set(StockPresenter.unitNameOf(this.app, this.unitId.get()));
        this.period.set(keys.period());
        this.picker.show(this.period.get());
        activate(keys.tab(), keys);
        keys.showInParent(this.scope);
        return true;
    }

    @Override
    public void publishParameters(CubeIntent intent) {
        var keys = new ReportsKeys(this.app, intent).withTab(this.scope.tab.get())
                .withPeriod(this.period.get());
        if (this.tab.get() != null) {
            this.tab.get()
                    .publishParameters(keys);
        }
    }

    private void onSelectTab(ReportTab tab) {
        if (tab != null && tab != this.scope.tab.get()) {
            // keys of the state: the parameters of the tab leaving stay behind
            activate(tab, new ReportsKeys(this.app));
        }
    }

    private void onPeriod(Period period) {
        this.period.set(period);
        this.picker.show(period);
        activate(this.scope.tab.get(), keysOfTheTab());
    }

    /** The keys as the tab on show has them: its own parameters kept. */
    private ReportsKeys keysOfTheTab() {
        var keys = new ReportsKeys(this.app);
        if (this.tab.get() != null) {
            this.tab.get()
                    .publishParameters(keys);
        }
        return keys;
    }

    /** The tab asked: the one alive when it is the same, a new one otherwise (the one leaving released). */
    private void activate(ReportTab name, ReportsKeys keys) {
        var s = this.scope;
        var live = this.tab.get();
        if (live == null || live.isReleased() || name != s.tab.get()) {
            if (live != null) {
                releaseChild(live);
            }
            live = switch (name) {
            case SALES -> new SalesTabPresenter(this);
            case UNITS -> new UnitsTabPresenter(this);
            case SERVICES -> new ServicesTabPresenter(this);
            case PETS, CATALOG, TOP, STOCK -> new TreeTabPresenter(this, name);
            case REFERRALS -> new ReferralsTabPresenter(this);
            case BASKET -> new BasketTabPresenter(this);
            };
            this.tab.set(live);
        }
        s.tab.set(name);
        live.applyParameters(keys, new ReportTabPresenter.TabContext(this.unitId.get(), this.period.get(), this.app
                .today()));
        s.body.set(live.scope());
    }
}
