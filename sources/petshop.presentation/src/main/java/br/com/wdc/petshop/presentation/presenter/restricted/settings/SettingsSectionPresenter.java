package br.com.wdc.petshop.presentation.presenter.restricted.settings;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.commons.function.ThrowingSupplier;
import br.com.wdc.framework.cube.ChildPresenter;
import br.com.wdc.framework.cube.Delivery;
import br.com.wdc.framework.cube.ErrorProp;
import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.i18n.Message;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.presentation.ApiErrorMessages;
import br.com.wdc.petshop.presentation.PetshopApplication;

/**
 * A section of the settings: a child of {@link SettingsPresenter}, alive from its first visit on. It loads its data off
 * the turn when it comes on show and what it shows changed (the unit, by default).
 *
 * @param <S> its scope
 * @param <D> what its load brings
 */
abstract class SettingsSectionPresenter<S extends Scope, D>
        extends ChildPresenter<PetshopApplication, SettingsPresenter, S> {

    /** What every section's scope has: the load, how the last save went, the save on its way. */
    record SectionState(Prop<Boolean> loading, Prop<Boolean> ready, ErrorProp<Message> error, Event onRetry,
            Prop<Message> message, Prop<Boolean> messageIsError, Prop<Boolean> saving) {
    }

    private final SectionState state;

    /** What the data at hand (or on its way) is for. */
    private final Prop<String> loadedFor = state("loadedFor");

    private final Delivery<D> load = this.<D>delivery(this::loaded, this::failed);

    protected SettingsSectionPresenter(SettingsPresenter owner, S scope, SectionState state) {
        super(owner, scope);
        this.state = state;
        state.onRetry()
                .bind(this::onRetry);
    }

    private void onRetry() {
        reload();
    }

    /** The section came on show: it loads what it lacks. */
    void activate() {
        if (!signature().equals(this.loadedFor.get())) {
            reload();
        }
    }

    /** What identifies the data: the unit, by default. */
    protected String signature() {
        return String.valueOf(this.owner.unitId());
    }

    /** Reads the data, off the turn. */
    protected abstract ThrowingSupplier<D> fetch();

    /** Shows what came. */
    protected abstract void fill(D data);

    void reload() {
        this.loadedFor.set(signature());
        this.state.loading()
                .set(true);
        this.load.start(fetch());
    }

    protected void say(Message message, boolean error) {
        this.state.message()
                .set(message);
        this.state.messageIsError()
                .set(error);
    }

    /** An action's refusal of the request, said; any other failure goes on (the application's notice). */
    protected void refused(ApiException refused) {
        if (!ApiErrorMessages.isTheRequests(refused)) {
            throw refused;
        }
        say(ApiErrorMessages.of(refused), true);
    }

    protected void saving(boolean on) {
        this.state.saving()
                .set(on);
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
                        : Messages.settingsLoadFailed());
    }
}
