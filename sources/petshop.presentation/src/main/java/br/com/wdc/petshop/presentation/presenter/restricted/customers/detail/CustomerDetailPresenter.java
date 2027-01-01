package br.com.wdc.petshop.presentation.presenter.restricted.customers.detail;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import br.com.wdc.framework.api.Api;
import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.cube.AbstractCubePresenter;
import br.com.wdc.framework.cube.ChildPresenter;
import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.Delivery;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.ScopeSlot;
import br.com.wdc.petshop.api.customer.CustomerGet;
import br.com.wdc.petshop.api.customer.CustomerStructs;
import br.com.wdc.petshop.api.customer.CustomerStructs.CustomerRow;
import br.com.wdc.petshop.api.pet.PetStructs.PetRow;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.presentation.ApiErrorMessages;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.detail.CustomerDetailScope.Card;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.detail.delete.CustomerDeleteKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.detail.pet.CustomerPetKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.list.CustomerListKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.petrecord.PetRecordHost;

/**
 * A customer's record: the header and the tabs (Data, Pets, History), each a child of its own, kept while the customer
 * stays (going back to a tab is at once). The tab on show is a parameter of the record: switching it makes no history
 * entry of its own. The header comes from the list's row when the user came from it, then from the actions.
 */
public class CustomerDetailPresenter extends AbstractCubePresenter<PetshopApplication, CustomerDetailScope>
        implements PetRecordHost {

    /** Where the pet record shows itself: in place of the tabs. */
    private final ScopeSlot childSlot = this.scope.child::set;

    /** The live tabs, by name; replaced, never changed in place. */
    private final Prop<Map<CustomerDetailTab, CustomerTab>> tabs = state("tabs", Map.of());

    /** The customer at hand, as the actions answered it. */
    private final Prop<CustomerRow> row = state("row");

    /** The customer whose header is at hand, or on its way. */
    private final Prop<Long> loadedFor = state("loadedFor");

    private final Delivery<CustomerRow> load = this.<CustomerRow>delivery(this::loaded, this::loadFailed)
            .complementary();

    public CustomerDetailPresenter(PetshopApplication app) {
        super(app, new CustomerDetailScope());
        this.scope.onSelectTab.bind(this::onSelectTab);
        this.scope.onBack.bind(this::onBack);
        this.scope.onDelete.bind(this::onDelete);
        this.scope.onRetry.bind(this::onRetry);
    }

    @Override
    public boolean applyParameters(CubeIntent intent, boolean initialization, boolean deepest) {
        var keys = new CustomerDetailKeys(this.app, intent);
        var s = this.scope;
        if (initialization) {
            var profile = this.app.getProfile();
            s.canDelete.set(profile != null && CustomerStructs.DELETERS.contains(profile.profile()));
        }
        var customerId = keys.customer();
        s.customer.set(customerId);
        if (customerId == null) {
            this.loadedFor.set(null);
            this.row.set(null);
            s.card.set(null);
            dropTabs();
            s.error.set(1, Messages.customersDetailMissing());
        } else if (!customerId.equals(this.loadedFor.get())) {
            // another customer: the header from the row clicked, if any, the rest on its way; the earlier one's tabs
            // go once the trip is accepted, and the new one's are made empty
            var clicked = keys.row() != null && customerId.equals(keys.row()
                    .id()) ? keys.row() : null;
            this.row.set(clicked);
            s.card.set(clicked == null ? null : new Card(clicked));
            s.error.clear();
            dropTabs();
            load(customerId);
        }
        keys.showInParent(s);
        if (customerId != null) {
            activate(keys.tab());
        } else {
            s.tabBody.set(null);
        }
        // the inner slot is the pet record's alone; a dialog over the record does not use it
        var petOpen = intent.getPlace()
                .getPath()
                .contains(CustomerPetKeys.PLACE);
        if (!petOpen) {
            s.child.set(null);
        }
        if (!deepest) {
            keys.withDetail(this);
            if (petOpen) {
                keys.withParentSlot(this.childSlot);
            }
        }
        return true;
    }

    @Override
    public void publishParameters(CubeIntent intent) {
        new CustomerDetailKeys(this.app, intent).withCustomer(this.scope.customer.get())
                .withTab(this.scope.tab.get());
    }

    /** The record's customer. */
    public Long customerId() {
        return this.scope.customer.get();
    }

    /** The customer at hand; {@code null} until it comes. */
    public CustomerRow row() {
        return this.row.get();
    }

    /** The customer changed (saved on the Data tab): the header and the tabs follow. */
    public void showCustomer(CustomerRow row) {
        this.row.set(row);
        this.scope.card.set(new Card(row));
        for (var tab : this.tabs.get()
                .values()) {
            tab.showCustomer(row);
        }
    }

    /** A pet of the customer was saved by the pet record: the Pets tab and the header's count follow. */
    @Override
    public void petSaved(PetRow pet) {
        if (this.tabs.get()
                .get(CustomerDetailTab.PETS) instanceof CustomerPetsTabPresenter pets) {
            pets.refresh();
        }
        var customerId = this.scope.customer.get();
        if (customerId != null) {
            load(customerId);
        }
    }

    // :: Events

    private void onSelectTab(CustomerDetailTab tab) {
        // with the pet record open, a tab leads back to the customer's record, in place of the pet's
        if (tab != null && this.scope.child.get() != null) {
            new CustomerDetailKeys(this.app).withTab(tab)
                    .flipReplacing();
            return;
        }
        if (tab == null || tab == this.scope.tab.get() || this.scope.customer.get() == null) {
            return;
        }
        // a tab is no stop of its own for Back: the record is one entry (marked before the address changes)
        this.app.replaceHistoryEntry();
        activate(tab);
    }

    /** In place of the record, as Back would. */
    private void onBack() {
        new CustomerListKeys(this.app).flipReplacing();
    }

    private void onDelete() {
        if (Boolean.TRUE.equals(this.scope.canDelete.get())) {
            new CustomerDeleteKeys(this.app).flip();
        }
    }

    private void onRetry() {
        var customerId = this.scope.customer.get();
        if (customerId != null) {
            load(customerId);
        }
    }

    // :: Tabs

    private void activate(CustomerDetailTab name) {
        var tab = this.tabs.get()
                .get(name);
        var created = tab == null || ((ChildPresenter<?, ?, ?>) tab).isReleased();
        if (created) {
            tab = switch (name) {
            case DATA -> new CustomerDataTabPresenter(this);
            case PETS -> new CustomerPetsTabPresenter(this);
            case HISTORY -> new CustomerHistoryTabPresenter(this);
            };
            var live = new LinkedHashMap<>(this.tabs.get());
            live.put(name, tab);
            this.tabs.set(Map.copyOf(live));
            var atHand = this.row.get();
            if (atHand != null) {
                tab.showCustomer(atHand);
            }
        }
        this.scope.tab.set(name);
        tab.enter(created);
        this.scope.tabBody.set(tab.scope());
    }

    /** The tabs at hand go, once the trip is accepted. */
    private void dropTabs() {
        var dropped = this.tabs.get();
        if (dropped.isEmpty()) {
            return;
        }
        this.tabs.set(Map.of());
        for (var tab : dropped.values()) {
            releaseChild((ChildPresenter<?, ?, ?>) tab);
        }
    }

    // :: Loading

    private void load(long customerId) {
        this.loadedFor.set(customerId);
        this.scope.loading.set(true);
        this.load.start(() -> this.app.actions()
                .run(new CustomerGet().withCustomerId(customerId))
                .customer());
    }

    private void loaded(CustomerRow row) {
        if (!Objects.equals(row.id(), this.scope.customer.get())) {
            return;
        }
        this.scope.loading.set(false);
        this.scope.error.clear();
        showCustomer(row);
    }

    private void loadFailed(Exception caught) {
        this.loadedFor.set(null);
        this.scope.loading.set(false);
        if (caught instanceof ApiException failure && (failure.is(CustomerStructs.Error.CUSTOMER_NOT_FOUND) || failure
                .is(Api.Error.NOT_FOUND))) {
            this.scope.error.set(2, Messages.customersDetailNotFound());
        } else {
            this.scope.error.set(3, Messages.customersDetailLoadFailed(ApiErrorMessages.reasonOf(caught)));
        }
    }
}
