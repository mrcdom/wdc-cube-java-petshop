package br.com.wdc.petshop.presentation.presenter.restricted.reports;

import java.time.LocalDate;
import java.util.Objects;

import br.com.wdc.framework.cube.AbstractCubePresenter;
import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.component.periodpicker.Period;
import br.com.wdc.petshop.presentation.component.periodpicker.PeriodPickerPresenter;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.Section;
import br.com.wdc.petshop.presentation.presenter.restricted.stock.StockPresenter;

/**
 * The reports: a tab per report, children of this screen, one alive at a time. The tab and the period are this
 * screen's parameters; each tab's are its own, written while it is the one on show (a link opens the tab as it was).
 * Switching the tab makes no new place: the screen's state and its address.
 */
public class ReportsPresenter extends AbstractCubePresenter<PetshopApplication, ReportsScope> {

    private final PeriodPickerPresenter picker;

    private ReportTabPresenter<?, ?> tab;

    private Period period = ReportsKeys.DEFAULT_PERIOD;

    private Long unitId;

    public ReportsPresenter(PetshopApplication app) {
        super(app, new ReportsScope());
        this.picker = new PeriodPickerPresenter(this, this::onPeriod);
        this.scope.periodPicker.set(this.picker.scope);
        this.scope.onSelectTab.bind(this::onSelectTab);
    }

    @Override
    public boolean applyParameters(CubeIntent intent, boolean initialization, boolean deepest) {
        var keys = new ReportsKeys(this.app, intent);
        var shell = new RestrictedKeys(this.app, intent).owner();
        if (!shell.allowEntry(Section.REPORTS, intent)) {
            return false;
        }
        this.unitId = shell.unitId();
        this.scope.unitName.set(StockPresenter.unitNameOf(this.app, this.unitId));
        this.period = keys.period();
        this.picker.show(this.period);
        activate(keys.tab(), keys);
        keys.showInParent(this.scope);
        return true;
    }

    @Override
    public void publishParameters(CubeIntent intent) {
        var keys = new ReportsKeys(this.app, intent).withTab(this.scope.tab.get())
                .withPeriod(this.period);
        if (this.tab != null) {
            this.tab.publishParameters(keys);
        }
    }

    private void onSelectTab(String tab) {
        if (tab != null && ReportsKeys.TABS.contains(tab) && !tab.equals(this.scope.tab.get())) {
            // keys of the state: the parameters of the tab leaving stay behind
            activate(tab, new ReportsKeys(this.app));
        }
    }

    private void onPeriod(Period period) {
        this.period = period;
        this.picker.show(period);
        activate(this.scope.tab.get(), keysOfTheTab());
    }

    /** The keys as the tab on show has them: its own parameters kept. */
    private ReportsKeys keysOfTheTab() {
        var keys = new ReportsKeys(this.app);
        if (this.tab != null) {
            this.tab.publishParameters(keys);
        }
        return keys;
    }

    /** The tab asked: the one alive when it is the same, a new one otherwise (the one leaving released). */
    private void activate(String name, ReportsKeys keys) {
        var s = this.scope;
        if (this.tab == null || this.tab.isReleased() || !Objects.equals(name, s.tab.get())) {
            if (this.tab != null) {
                releaseChild(this.tab);
            }
            this.tab = switch (name) {
            case "units" -> new UnitsTabPresenter(this);
            case "services" -> new ServicesTabPresenter(this);
            case "pets", "catalog", "top", "stock" -> new TreeTabPresenter(this, name);
            case "referrals" -> new ReferralsTabPresenter(this);
            case "basket" -> new BasketTabPresenter(this);
            default -> new SalesTabPresenter(this);
            };
        }
        s.tab.set(name);
        this.tab.applyParameters(keys, new ReportTabPresenter.TabContext(this.unitId, this.period, LocalDate.now()));
        s.body.set(this.tab.scope());
    }
}
