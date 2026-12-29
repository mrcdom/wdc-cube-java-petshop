package br.com.wdc.petshop.presentation.presenter.restricted.petrecord;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import br.com.wdc.framework.api.Api;
import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.cube.AbstractCubePresenter;
import br.com.wdc.framework.cube.ChildPresenter;
import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.Delivery;
import br.com.wdc.petshop.api.pet.PetGet;
import br.com.wdc.petshop.api.pet.PetStructs;
import br.com.wdc.petshop.api.pet.PetStructs.PetRow;
import br.com.wdc.petshop.api.pet.PetStructs.VaccineRow;
import br.com.wdc.petshop.api.user.UserStructs;
import br.com.wdc.petshop.i18n.Message;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.presentation.ApiErrorMessages;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.petrecord.PetRecordScope.Header;
import br.com.wdc.petshop.presentation.presenter.restricted.petrecord.tabs.PetDataTabPresenter;
import br.com.wdc.petshop.presentation.presenter.restricted.petrecord.tabs.PetNotesTabPresenter;
import br.com.wdc.petshop.presentation.presenter.restricted.petrecord.tabs.PetPedigreeTabPresenter;
import br.com.wdc.petshop.presentation.presenter.restricted.petrecord.tabs.PetPhotosTabPresenter;
import br.com.wdc.petshop.presentation.presenter.restricted.petrecord.tabs.PetSummaryTabPresenter;
import br.com.wdc.petshop.presentation.presenter.restricted.petrecord.tabs.PetVaccinesTabPresenter;
import br.com.wdc.petshop.presentation.presenter.restricted.petrecord.tabs.PetWeightTabPresenter;

/**
 * A pet's record, mounted at more than one place: each mount extends this and says what is its own (its keys, where the
 * user came from, the way back, the customer of a new pet, who wants to know of a pet saved). The tabs are children,
 * kept while the pet stays; the tab on show is a parameter of the mount, and switching it makes no history entry of its
 * own. Without a pet, the record is the registration of a new one, on its Data tab alone.
 */
public abstract class PetRecordPresenter extends AbstractCubePresenter<PetshopApplication, PetRecordScope> {

    /** A new registration, in {@link PetRecordScope#shownFor}. */
    private static final Long NEW = 0L;

    private final Delivery<PetRow> load = this.<PetRow>delivery(this::loaded, this::loadFailed)
            .complementary();

    protected PetRecordPresenter(PetshopApplication app) {
        super(app, new PetRecordScope());
        this.scope.onSelectTab.bind(this::onSelectTab);
        this.scope.onBack.bind(this::onBack);
        this.scope.onOpenCustomer.bind(this::onOpenCustomer);
        this.scope.onRetry.bind(this::onRetry);
    }

    // :: The mount

    /** The mount's keys over {@code intent}. */
    protected abstract PetRecordKeys keys(CubeIntent intent);

    /** Where the user came from, for the header. */
    protected abstract Message origin();

    /** Back to the mount's owner. */
    protected abstract void goBack();

    /** The customer a new pet is registered for; {@code null}: chosen in the registration. */
    // a hook: the mounts that read the address override it (CustomerPetPresenter)
    @SuppressWarnings("java:S1172")
    protected Long fixedCustomerOf(CubeIntent intent) {
        return null;
    }

    /** Who wants to know when a pet is saved; {@code null}: no one. */
    // a hook: the mounts that read the address override it (CustomerPetPresenter)
    @SuppressWarnings("java:S1172")
    protected PetRecordHost hostOf(CubeIntent intent) {
        return null;
    }

    /** Whether the record leads to the pet's customer's record (the mount is not already in it). */
    protected boolean opensCustomer() {
        return false;
    }

    /** Opens the customer's record. */
    protected void openCustomer(long customerId) {
    }

    // :: The trip

    @Override
    public boolean applyParameters(CubeIntent intent, boolean initialization, boolean deepest) {
        var keys = keys(intent);
        var s = this.scope;
        if (initialization) {
            s.origin.set(origin());
            s.canOpenCustomer.set(opensCustomer());
        }
        s.fixedCustomer.set(fixedCustomerOf(intent));
        s.host.set(hostOf(intent));
        var petId = keys.petId();
        if (!Objects.equals(petId == null ? NEW : petId, s.shownFor.get())) {
            dropTabs();
            s.shownFor.set(petId == null ? NEW : petId);
            s.petId.set(petId);
            var row = petId != null && keys.pet() != null && petId.equals(keys.pet()
                    .id()) ? keys.pet() : null;
            s.row.set(row);
            s.header.set(row == null ? null : headerOf(row));
            s.error.clear();
            if (petId != null) {
                load(petId);
            }
        }
        keys.showInParent(s);
        activate(petId == null ? PetTab.DATA : keys.recordTab());
        return true;
    }

    @Override
    public void publishParameters(CubeIntent intent) {
        var keys = keys(intent);
        keys.withPetId(this.scope.petId.get());
        keys.withRecordTab(this.scope.petId.get() == null ? null : this.scope.recordTab.get());
    }

    // :: What the tabs ask

    /** The record's pet; {@code null} on a new registration. */
    public Long petId() {
        return this.scope.petId.get();
    }

    /** The pet at hand; {@code null} until it comes. */
    public PetRow row() {
        return this.scope.row.get();
    }

    /** The customer a new pet is registered for, when the mount fixes one. */
    public Long fixedCustomer() {
        return this.scope.fixedCustomer.get();
    }

    /** The profile at hand, as the record's tabs decide what to offer. */
    public UserStructs.Profile profile() {
        var profile = this.app.getProfile();
        return profile == null ? null : profile.profile();
    }

    /** A new pet was registered: the record becomes its record, on the Photos tab (the next step), in place. */
    public void petCreated(PetRow row) {
        var s = this.scope;
        s.shownFor.set(row.id());
        s.petId.set(row.id());
        showPet(row);
        var host = s.host.get();
        if (host != null) {
            host.petSaved(row);
        }
        // the pet entered the address: written over the entry, Back skips the empty form
        this.app.replaceHistoryEntry();
        activate(PetTab.PHOTOS);
    }

    /** The pet changed (its data, weighings, photos): the header and the tabs follow, and the host is told. */
    public void petChanged(PetRow row) {
        showPet(row);
        var host = this.scope.host.get();
        if (host != null) {
            host.petSaved(row);
        }
    }

    /** The vaccines were saved: the summary's next dose follows. */
    public void vaccinesSaved(long petId, List<VaccineRow> vaccines) {
        if (this.scope.tabs.get()
                .get(PetTab.SUMMARY) instanceof PetSummaryTabPresenter summary) {
            summary.vaccinesChanged(petId, vaccines);
        }
    }

    /** Opens another pet in the same record (a relative of the pedigree): the same place, another pet. */
    public void openPet(long petId) {
        var s = this.scope;
        if (Objects.equals(petId, s.petId.get())) {
            return;
        }
        dropTabs();
        s.shownFor.set(petId);
        s.petId.set(petId);
        s.row.set(null);
        s.header.set(null);
        s.error.clear();
        load(petId);
        activate(PetTab.SUMMARY);
    }

    /** Back to where the record was opened from (the Data tab of a new pet gives up). */
    public void back() {
        goBack();
    }

    // :: Events

    private void onSelectTab(PetTab tab) {
        if (tab == null || this.scope.petId.get() == null || tab == this.scope.recordTab.get()) {
            return;
        }
        // a tab is no stop of its own for Back: the record is one entry (marked before the address changes)
        this.app.replaceHistoryEntry();
        activate(tab);
    }

    private void onBack() {
        goBack();
    }

    private void onOpenCustomer() {
        var header = this.scope.header.get();
        if (opensCustomer() && header != null && header.customerId != null) {
            openCustomer(header.customerId);
        }
    }

    private void onRetry() {
        var petId = this.scope.petId.get();
        if (petId != null) {
            load(petId);
        }
    }

    // :: Tabs

    private void activate(PetTab name) {
        var s = this.scope;
        var tab = s.tabs.get()
                .get(name);
        var created = tab == null || ((ChildPresenter<?, ?, ?>) tab).isReleased();
        if (created) {
            tab = switch (name) {
            case SUMMARY -> new PetSummaryTabPresenter(this);
            case DATA -> new PetDataTabPresenter(this);
            case VACCINES -> new PetVaccinesTabPresenter(this);
            case MEDICAL_NOTES -> new PetNotesTabPresenter(this);
            case WEIGHT -> new PetWeightTabPresenter(this);
            case PEDIGREE -> new PetPedigreeTabPresenter(this);
            case PHOTOS -> new PetPhotosTabPresenter(this);
            };
            var tabs = new LinkedHashMap<>(s.tabs.get());
            tabs.put(name, tab);
            s.tabs.set(Map.copyOf(tabs));
            var row = s.row.get();
            if (row != null) {
                tab.showPet(row);
            }
        }
        s.recordTab.set(name);
        tab.enter(created);
        s.tabBody.set(tab.scope());
    }

    /** The tabs at hand go, once the trip is accepted. */
    private void dropTabs() {
        var tabs = this.scope.tabs.get();
        if (tabs.isEmpty()) {
            return;
        }
        this.scope.tabs.set(Map.of());
        for (var tab : tabs.values()) {
            releaseChild((ChildPresenter<?, ?, ?>) tab);
        }
    }

    // :: Loading the pet

    private void load(long petId) {
        this.scope.loading.set(true);
        this.load.start(() -> this.app.actions()
                .run(new PetGet().withPetId(petId))
                .pet());
    }

    private void loaded(PetRow row) {
        // the record may have gone to another pet meanwhile
        if (!Objects.equals(row.id(), this.scope.petId.get())) {
            return;
        }
        this.scope.loading.set(false);
        this.scope.error.clear();
        showPet(row);
    }

    private void loadFailed(Exception caught) {
        this.scope.loading.set(false);
        if (caught instanceof ApiException failure && (failure.is(PetStructs.Error.PET_NOT_FOUND) || failure.is(
                Api.Error.NOT_FOUND))) {
            this.scope.error.set(1, Messages.petsRecordNotFound());
        } else {
            this.scope.error.set(2, Messages.petsRecordLoadFailed(ApiErrorMessages.reasonOf(caught)));
        }
    }

    private void showPet(PetRow row) {
        this.scope.row.set(row);
        this.scope.header.set(headerOf(row));
        for (var tab : this.scope.tabs.get()
                .values()) {
            tab.showPet(row);
        }
    }

    private Header headerOf(PetRow row) {
        var header = new Header();
        header.id = row.id();
        header.name = row.name();
        header.speciesId = row.speciesId();
        header.speciesName = row.speciesName();
        header.breedName = row.breedName();
        header.sex = row.sex();
        header.size = row.size();
        header.birth = row.birth();
        header.neutered = row.neutered();
        header.customerId = row.customerId();
        header.customerName = row.customerName();
        var main = row.photos()
                .stream()
                .filter(photo -> Objects.equals(photo.id(), row.mainPhotoId()))
                .findFirst()
                .orElse(null);
        header.picture = this.app.pictures()
                .pet(row.id(), main == null ? null : main.id(), main == null ? null : main.type());
        return header;
    }
}
