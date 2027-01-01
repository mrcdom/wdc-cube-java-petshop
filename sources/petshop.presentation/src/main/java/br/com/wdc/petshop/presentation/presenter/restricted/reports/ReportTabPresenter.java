package br.com.wdc.petshop.presentation.presenter.restricted.reports;

import java.time.LocalDate;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.cube.ChildPresenter;
import br.com.wdc.framework.cube.Delivery;
import br.com.wdc.framework.cube.ErrorProp;
import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.framework.commons.function.ThrowingSupplier;
import br.com.wdc.petshop.i18n.Message;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.presentation.ApiErrorMessages;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.component.periodpicker.Period;

/**
 * A tab of the reports: a child of {@link ReportsPresenter}, one alive at a time. It loads its own report off the turn,
 * and loads again only when the unit, the period, the day or its own parameters change; each tab has its own parameters
 * in the address, written while it is the one on show.
 *
 * @param <S> its scope
 * @param <D> what its load brings
 */
abstract class ReportTabPresenter<S extends Scope, D>
        extends ChildPresenter<PetshopApplication, ReportsPresenter, S> {

    /** What the owner gives each tab: the unit ({@code null}: every one), the period and today. */
    record TabContext(Long unitId, Period period, LocalDate day) {
    }

    /** The scope's load state, which every tab's scope has. */
    record TabState(Prop<Boolean> loading, Prop<Boolean> ready, ErrorProp<Message> error, Event onRetry) {
    }

    private final TabState state;

    protected final Prop<TabContext> context = state("context");

    /** What the data at hand (or on its way) is for. */
    private final Prop<String> loadedFor = state("loadedFor");

    private final Delivery<D> load = this.<D>delivery(this::loaded, this::failed);

    protected ReportTabPresenter(ReportsPresenter owner, S scope, TabState state) {
        super(owner, scope);
        this.state = state;
        state.onRetry()
                .bind(this::onRetry);
    }

    private void onRetry() {
        reload();
    }

    /** The tab from the address; it loads when what it shows changed. */
    void applyParameters(ReportsKeys keys, TabContext context) {
        this.context.set(context);
        readParameters(keys);
        if (!signature().equals(this.loadedFor.get())) {
            reload();
        }
    }

    /** Writes the tab's own parameters. */
    void publishParameters(ReportsKeys keys) {
    }

    protected void readParameters(ReportsKeys keys) {
    }

    /** What identifies the data: the unit, the period and the day by default. */
    protected String signature() {
        var asked = this.context.get();
        return asked.unitId() + "|" + asked.period()
                .code() + "|" + asked.day();
    }

    /** Reads the report, off the turn. */
    protected abstract ThrowingSupplier<D> fetch(TabContext context);

    /** Shows what came. */
    protected abstract void fill(D data);

    protected void reload() {
        this.loadedFor.set(signature());
        this.state.loading()
                .set(true);
        this.load.start(fetch(this.context.get()));
    }

    private void loaded(D data) {
        fill(data);
        this.state.loading()
                .set(false);
        this.state.ready()
                .set(true);
        this.state.error()
                .clear();
    }

    private void failed(Exception caught) {
        this.loadedFor.set(null);
        this.state.loading()
                .set(false);
        this.state.error()
                .set(1, caught instanceof ApiException refused ? ApiErrorMessages.of(refused)
                        : Messages.reportsLoadFailed());
    }
}
