package br.com.wdc.petshop.presentation.presenter.restricted.pets.detail;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.petshop.i18n.Message;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.detail.CustomerDetailKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.detail.CustomerDetailTab;
import br.com.wdc.petshop.presentation.presenter.restricted.petrecord.PetRecordKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.petrecord.PetRecordPresenter;
import br.com.wdc.petshop.presentation.presenter.restricted.pets.list.PetListKeys;

/**
 * The pet record opened from the pets' list: a new pet's customer is chosen in it; it leads to the customer's record.
 */
public class PetDetailPresenter extends PetRecordPresenter {

    public PetDetailPresenter(PetshopApplication app) {
        super(app);
    }

    @Override
    protected PetRecordKeys keys(CubeIntent intent) {
        return new PetDetailKeys(this.app, intent);
    }

    @Override
    protected Message origin() {
        return Messages.sectionsPets();
    }

    /** In place of the record, as Back would. */
    @Override
    protected void goBack() {
        new PetListKeys(this.app).flipReplacing();
    }

    @Override
    protected boolean opensCustomer() {
        return true;
    }

    @Override
    protected void openCustomer(long customerId) {
        new CustomerDetailKeys(this.app).withCustomer(customerId)
                .withTab(CustomerDetailTab.PETS)
                .flip();
    }
}
