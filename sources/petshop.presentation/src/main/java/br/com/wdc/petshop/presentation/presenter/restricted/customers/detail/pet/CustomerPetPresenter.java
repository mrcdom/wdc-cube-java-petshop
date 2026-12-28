package br.com.wdc.petshop.presentation.presenter.restricted.customers.detail.pet;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.petshop.i18n.Message;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.detail.CustomerDetailKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.detail.CustomerDetailTab;
import br.com.wdc.petshop.presentation.presenter.restricted.petrecord.PetRecordHost;
import br.com.wdc.petshop.presentation.presenter.restricted.petrecord.PetRecordKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.petrecord.PetRecordPresenter;

/**
 * The pet record inside the customer's record: drawn where the record offers, registers pets for the record's
 * customer, and tells the record when one is saved (its Pets tab and header follow).
 */
public class CustomerPetPresenter extends PetRecordPresenter {

    public CustomerPetPresenter(PetshopApplication app) {
        super(app);
    }

    @Override
    protected PetRecordKeys keys(CubeIntent intent) {
        return new CustomerPetKeys(this.app, intent);
    }

    @Override
    protected Message origin() {
        return Messages.customersDetailPetOrigin();
    }

    /** Back to the customer's record, on its Pets tab, in place of the pet's, as Back would. */
    @Override
    protected void goBack() {
        new CustomerDetailKeys(this.app).withTab(CustomerDetailTab.PETS)
                .flipReplacing();
    }

    @Override
    protected Long fixedCustomerOf(CubeIntent intent) {
        return new CustomerPetKeys(this.app, intent).customer();
    }

    @Override
    protected PetRecordHost hostOf(CubeIntent intent) {
        return new CustomerPetKeys(this.app, intent).detail();
    }
}
