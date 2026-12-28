package br.com.wdc.petshop.api.supplier;

import java.util.Set;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionParam;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.Api;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.framework.api.ParamType;
import br.com.wdc.petshop.api.user.UserStructs.Profile;

/** Deletes a supplier with no products and no purchase orders (profile MANAGER). */
public final class SupplierDelete implements ApiAction<SupplierDelete.Outcome> {

    /** Who may carry it out. */
    public static final Set<String> ROLES = Profile.roles(SupplierStructs.WRITERS);

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final Long supplierId;

    public SupplierDelete() {
        this(null);
    }

    private SupplierDelete(Long supplierId) {
        this.supplierId = supplierId;
    }

    /** The supplier. */
    public SupplierDelete withSupplierId(Long supplierId) {
        return new SupplierDelete(supplierId);
    }

    public Long supplierId() {
        return supplierId;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers: no body.
     *
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(ApiTiming timing) {
    }

    /** {@code DELETE /suppliers/{supplierId}}. */
    public static final class Contract extends ActionContract<SupplierDelete, Void, Outcome> {

        private final ActionParam<Long> supplierId = path("supplierId", ParamType.LONG, "The supplier");

        private Contract() {
            super(HttpMethod.DELETE, "/suppliers/{supplierId}", "supplier",
                    "Deletes a supplier (profile MANAGER)",
                    ActionAnswer.none(),
                    Api.Error.FORBIDDEN,
                    SupplierStructs.Error.SUPPLIER_NOT_FOUND,
                    SupplierStructs.Error.SUPPLIER_IN_USE);
        }

        @Override
        protected void write(ActionRequest request, SupplierDelete action) {
            request.set(this.supplierId, action.supplierId());
        }

        @Override
        protected SupplierDelete read(ActionRequest request) {
            return new SupplierDelete()
                    .withSupplierId(request.get(this.supplierId));
        }

        @Override
        protected Outcome outcome(ApiReply<Void> reply) {
            return new Outcome(reply.timing());
        }
    }
}
