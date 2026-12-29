package br.com.wdc.petshop.presentation.presenter.restricted.customers.detail;

import java.util.Objects;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.petshop.api.customer.CustomerStructs;
import br.com.wdc.petshop.api.customer.CustomerStructs.CustomerRow;
import br.com.wdc.petshop.api.customer.CustomerUpdate;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.form.CustomerFormPresenter;

/**
 * The record's Data tab: the customer form, saved in place (the record stays, its header follows). Shown with no way
 * to change it to a profile that may not.
 */
public class CustomerDataTabPresenter extends CustomerFormPresenter implements CustomerTab {

    private final CustomerDetailPresenter detail;

    /** The customer as last shown or saved. */
    private CustomerRow row;

    public CustomerDataTabPresenter(CustomerDetailPresenter detail) {
        super(detail);
        this.detail = detail;
        this.scope.onSave.bind(this::onSave);
        this.scope.onCancel.bind(this::onCancel);
        var profile = this.app.getProfile();
        setReadOnly(profile == null || !CustomerStructs.WRITERS.contains(profile.profile()));
    }

    @Override
    public void enter(boolean created) {
        // nothing of its own: the record hands it the customer
    }

    /** A customer that comes again does not wipe out what is being changed. */
    @Override
    public void showCustomer(CustomerRow row) {
        if (this.row != null && Objects.equals(this.row.id(), row.id()) && Boolean.TRUE.equals(this.scope.dirty
                .get())) {
            return;
        }
        this.row = row;
        show(row, row.unitId());
    }

    private void onSave() {
        if (this.row == null || Boolean.TRUE.equals(this.scope.readOnly.get()) || !submit()) {
            return;
        }
        this.scope.error.clear();
        try {
            var saved = this.app.actions()
                    .run(new CustomerUpdate()
                            .withCustomerId(this.row.id())
                            .withFields(read()))
                    .customer();
            saved();
            this.detail.showCustomer(saved);
        } catch (ApiException refused) {
            if (!refused(refused)) {
                throw refused;
            }
        }
    }

    /** Back to the customer as last shown. */
    private void onCancel() {
        if (this.row != null) {
            show(this.row, this.row.unitId());
        }
    }
}
