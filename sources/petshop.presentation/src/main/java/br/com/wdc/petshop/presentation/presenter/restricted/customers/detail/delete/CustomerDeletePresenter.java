package br.com.wdc.petshop.presentation.presenter.restricted.customers.detail.delete;

import java.util.Objects;

import br.com.wdc.framework.api.Api;
import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.cube.AbstractCubePresenter;
import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.Delivery;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.ScopeSlot;
import br.com.wdc.petshop.api.customer.CustomerDelete;
import br.com.wdc.petshop.api.customer.CustomerGet;
import br.com.wdc.petshop.api.customer.CustomerStructs;
import br.com.wdc.petshop.api.customer.CustomerStructs.CustomerRow;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.presentation.ApiErrorMessages;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.detail.CustomerDetailKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.list.CustomerListKeys;

/**
 * Confirms and deletes a customer, with their pets. The question names them from the record under the dialog, or, on an
 * address opened as it is, once the customer comes. A customer with visits or purchases does not go: the refusal stays
 * in the dialog.
 */
public class CustomerDeletePresenter extends AbstractCubePresenter<PetshopApplication, CustomerDeleteScope> {

    private final Prop<Long> customerId = state("customerId");

    /** The modal layer, from the level above on each trip: the release takes the dialog away. */
    private ScopeSlot modalSlot;

    private final Delivery<CustomerRow> load = this.<CustomerRow>delivery(this::ask).complementary();

    public CustomerDeletePresenter(PetshopApplication app) {
        super(app, new CustomerDeleteScope());
        this.scope.onConfirm.bind(this::onConfirm);
        this.scope.onClose.bind(this::onClose);
    }

    @Override
    public boolean applyParameters(CubeIntent intent, boolean initialization, boolean deepest) {
        var keys = new CustomerDeleteKeys(this.app, intent);
        if (initialization) {
            var profile = this.app.getProfile();
            this.scope.allowed.set(profile != null && CustomerStructs.DELETERS.contains(profile.profile()));
        }
        var id = keys.customer();
        if (!Objects.equals(id, this.customerId.get())) {
            this.customerId.set(id);
            this.scope.error.clear();
            var known = keys.detail() == null ? null
                    : keys.detail()
                            .row();
            if (known != null && Objects.equals(known.id(), id)) {
                ask(known);
            } else if (id != null) {
                this.scope.question.set(null);
                this.load.start(() -> this.app.actions()
                        .run(new CustomerGet().withCustomerId(id))
                        .customer());
            }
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

    private void ask(CustomerRow row) {
        if (Objects.equals(row.id(), this.customerId.get())) {
            this.scope.question.set(Messages.customersDeleteQuestion(row.name(), row.petCount()));
        }
    }

    /** In place of the dialog, as Back would: the record stays as it is. */
    private void onClose() {
        new CustomerDetailKeys(this.app).flipReplacing();
    }

    /**
     * The record is gone: the list in place of the dialog and of the record's entries (framework ADR 0114), so Back
     * does not return to it; loaded again (the list's own presenter is new).
     */
    private void onConfirm() {
        var id = this.customerId.get();
        if (id == null || !Boolean.TRUE.equals(this.scope.allowed.get())) {
            return;
        }
        this.scope.error.clear();
        try {
            this.app.actions()
                    .run(new CustomerDelete().withCustomerId(id));
        } catch (ApiException refused) {
            if (refused.is(CustomerStructs.Error.CUSTOMER_IN_USE) || refused.is(
                    CustomerStructs.Error.CUSTOMER_NOT_FOUND) || refused.is(Api.Error.FORBIDDEN)) {
                this.scope.error.set(1, ApiErrorMessages.of(refused));
                return;
            }
            throw refused;
        }
        new CustomerListKeys(this.app).flipReplacing(CustomerDetailKeys.PLACE);
    }
}
