package br.com.wdc.petshop.presentation.presenter.restricted.customers.detail;

import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.cube.ChildPresenter;
import br.com.wdc.framework.cube.Delivery;
import br.com.wdc.petshop.api.customer.CustomerStructs.CustomerRow;
import br.com.wdc.petshop.api.pet.PetQuery;
import br.com.wdc.petshop.api.pet.PetStructs;
import br.com.wdc.petshop.api.pet.PetStructs.PetRow;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.presentation.ApiErrorMessages;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.detail.pet.CustomerPetKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.structs.PetCard;

/**
 * The record's Pets tab: the customer's pets, loaded when the tab is first shown and again when the pet record saves
 * one; a card opens the pet's record inside the customer's.
 */
public class CustomerPetsTabPresenter
        extends ChildPresenter<PetshopApplication, CustomerDetailPresenter, CustomerPetsTabScope>
        implements CustomerTab {

    /** The most pets a customer has. */
    static final int MOST = 100;

    /** The rows at hand, which the pet record opens with before its pet comes. */
    private List<PetRow> rawRows = List.of();

    private final Delivery<List<PetRow>> load = this.<List<PetRow>>delivery(this::loaded, this::loadFailed)
            .complementary();

    public CustomerPetsTabPresenter(CustomerDetailPresenter owner) {
        super(owner, new CustomerPetsTabScope());
        var profile = this.app.getProfile();
        this.scope.canCreate.set(profile != null && PetStructs.WRITERS.contains(profile.profile()));
        this.scope.onRetry.bind(this::onRetry);
        this.scope.onNew.bind(this::onNew);
        this.scope.onOpen.bind(this::onOpen);
    }

    @Override
    public void enter(boolean created) {
        if (created) {
            refresh();
        }
    }

    @Override
    public void showCustomer(CustomerRow row) {
        // the pets come in a load of their own
    }

    /** Loads the pets again: a pet was saved. */
    public void refresh() {
        var customerId = this.owner.customerId();
        if (customerId == null) {
            return;
        }
        this.scope.loading.set(true);
        this.load.start(() -> this.app.actions()
                .run(new PetQuery()
                        .withCustomerId(customerId)
                        .withSize(MOST))
                .page()
                .items());
    }

    private void onRetry() {
        refresh();
    }

    /** A new pet's record, its customer this one. */
    private void onNew() {
        if (Boolean.TRUE.equals(this.scope.canCreate.get())) {
            new CustomerPetKeys(this.app).withPetId(null)
                    .flip();
        }
    }

    private void onOpen(Long petId) {
        var row = this.rawRows.stream()
                .filter(each -> Objects.equals(each.id(), petId))
                .findFirst()
                .orElse(null);
        if (row != null) {
            new CustomerPetKeys(this.app).withPetId(petId)
                    .withPet(row)
                    .flip();
        }
    }

    private void loaded(List<PetRow> pets) {
        this.scope.loading.set(false);
        this.scope.error.clear();
        this.rawRows = pets;
        var pictures = this.app.pictures();
        this.scope.pets.set(pets.stream()
                .map(pet -> PetCard.of(pet, pictures))
                .toList());
    }

    private void loadFailed(Exception caught) {
        this.scope.loading.set(false);
        this.scope.error.set(1, Messages.customersPetsTabLoadFailed(ApiErrorMessages.reasonOf(caught)));
    }
}
