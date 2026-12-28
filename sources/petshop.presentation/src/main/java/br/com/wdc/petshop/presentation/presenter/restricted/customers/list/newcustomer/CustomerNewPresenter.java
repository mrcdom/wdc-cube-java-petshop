package br.com.wdc.petshop.presentation.presenter.restricted.customers.list.newcustomer;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.cube.AbstractCubePresenter;
import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.ScopeSlot;
import br.com.wdc.petshop.api.customer.CustomerCreate;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.detail.CustomerDetailKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.detail.CustomerDetailTab;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.form.CustomerFormPresenter;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.list.CustomerListKeys;

/**
 * The registration of a new customer: the customer form in a dialog over the list. Saving opens the new customer's
 * record, on the Pets tab (registering a pet comes next), in place of the dialog; closing goes back to the list as it
 * was, reloading nothing.
 */
public class CustomerNewPresenter extends AbstractCubePresenter<PetshopApplication, CustomerNewScope> {

    private final CustomerFormPresenter form;

    /** The modal layer, from the level above on each trip: the release takes the dialog away. */
    private ScopeSlot modalSlot;

    public CustomerNewPresenter(PetshopApplication app) {
        super(app, new CustomerNewScope());
        this.form = new CustomerFormPresenter(this);
        this.scope.form.set(this.form.scope);
        this.scope.onClose.bind(this::onClose);
        this.form.scope.onSave.bind(this::onSave);
        this.form.scope.onCancel.bind(this::onCancel);
    }

    private void onCancel() {
        onClose();
    }

    @Override
    public boolean applyParameters(CubeIntent intent, boolean initialization, boolean deepest) {
        var keys = new CustomerNewKeys(this.app, intent);
        if (initialization) {
            this.form.show(null, keys.shell()
                    .unitId());
        }
        this.modalSlot = keys.modalSlot();
        this.modalSlot.setScope(this.scope);
        return true;
    }

    /** Only while the layer still shows this dialog: from one dialog to another, the next one holds it already. */
    @Override
    public void release() {
        if (this.modalSlot != null && this.app.getRootScope().modal.get() == this.scope) {
            this.modalSlot.setScope(null);
        }
        super.release();
    }

    /** In place of the dialog, as Back would. */
    private void onClose() {
        new CustomerListKeys(this.app).flipReplacing();
    }

    /** A refusal of the form's stays in the form; the record opens in place of the dialog, without waiting for it. */
    private void onSave() {
        if (!this.form.submit()) {
            return;
        }
        this.form.scope.error.clear();
        try {
            var created = this.app.actions()
                    .run(new CustomerCreate().withFields(this.form.read()))
                    .customer();
            this.form.scope.dirty.set(false);
            new CustomerDetailKeys(this.app).withCustomer(created.id())
                    .withTab(CustomerDetailTab.PETS)
                    .withRow(created)
                    .flipReplacing();
        } catch (ApiException refused) {
            if (!this.form.refused(refused)) {
                throw refused;
            }
        }
    }
}
