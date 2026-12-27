package br.com.wdc.petshop.presentation.presenter.restricted.customers.detail;

import java.util.List;

import br.com.wdc.framework.cube.ChildPresenter;
import br.com.wdc.framework.cube.Delivery;
import br.com.wdc.petshop.api.customer.CustomerPetQuery;
import br.com.wdc.petshop.api.customer.CustomerPetQuery.CustomerPet;
import br.com.wdc.petshop.api.customer.CustomerStructs.CustomerRow;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.presentation.ApiErrorMessages;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.detail.CustomerPetsTabScope.PetCard;

/** The record's Pets tab: the customer's pets, loaded when the tab is first shown. */
public class CustomerPetsTabPresenter
        extends ChildPresenter<PetshopApplication, CustomerDetailPresenter, CustomerPetsTabScope>
        implements CustomerTab {

    private final Delivery<List<CustomerPet>> load = this.<List<CustomerPet>>delivery(this::loaded,
            this::loadFailed)
            .complementary();

    public CustomerPetsTabPresenter(CustomerDetailPresenter owner) {
        super(owner, new CustomerPetsTabScope());
        this.scope.onRetry.bind(this::onRetry);
    }

    @Override
    public void enter(boolean created) {
        if (created) {
            reload();
        }
    }

    @Override
    public void showCustomer(CustomerRow row) {
        // the pets come in a load of their own
    }

    private void onRetry() {
        reload();
    }

    private void reload() {
        var customerId = this.owner.customerId();
        if (customerId == null) {
            return;
        }
        this.scope.loading.set(true);
        this.load.start(() -> this.app.actions()
                .run(new CustomerPetQuery().withCustomerId(customerId))
                .pets());
    }

    private void loaded(List<CustomerPet> pets) {
        this.scope.loading.set(false);
        this.scope.error.clear();
        this.scope.pets.set(pets.stream()
                .map(pet -> new PetCard(pet.id(), pet.name(), pet.speciesId(), pet.speciesName(), pet.breedName(), pet
                        .sex(), pet.size(), pet.birth(), pet.neutered()))
                .toList());
    }

    private void loadFailed(Exception caught) {
        this.scope.loading.set(false);
        this.scope.error.set(1, Messages.customersPetsTabLoadFailed(ApiErrorMessages.reasonOf(caught)));
    }
}
