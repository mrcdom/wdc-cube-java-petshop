package br.com.wdc.petshop.api.supplier;

import java.util.Set;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionBody;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionParam;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.Api;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.framework.api.ParamType;
import br.com.wdc.petshop.api.supplier.SupplierStructs.SupplierFields;
import br.com.wdc.petshop.api.supplier.SupplierStructs.SupplierRow;
import br.com.wdc.petshop.api.user.UserStructs.Profile;

/** Changes a supplier's registration: every field, as a creation writes them (profile MANAGER). */
public final class SupplierUpdate implements ApiAction<SupplierUpdate.Outcome> {

    /** Who may carry it out. */
    public static final Set<String> ROLES = Profile.roles(SupplierStructs.WRITERS);

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final Long supplierId;

    private final SupplierFields fields;

    public SupplierUpdate() {
        this(null, null);
    }

    private SupplierUpdate(Long supplierId, SupplierFields fields) {
        this.supplierId = supplierId;
        this.fields = fields;
    }

    /** The supplier. */
    public SupplierUpdate withSupplierId(Long supplierId) {
        return new SupplierUpdate(supplierId, fields);
    }

    public Long supplierId() {
        return supplierId;
    }

    /** What the registration writes. */
    public SupplierUpdate withFields(SupplierFields fields) {
        return new SupplierUpdate(supplierId, fields);
    }

    public SupplierFields fields() {
        return fields;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param supplier the supplier as it now stands
     * @param timing   how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(SupplierRow supplier, ApiTiming timing) {
    }

    /** {@code PUT /suppliers/{supplierId}}. */
    public static final class Contract extends ActionContract<SupplierUpdate, SupplierRow, Outcome> {

        private final ActionParam<Long> supplierId = path("supplierId", ParamType.LONG, "The supplier");
        private final ActionBody<SupplierFields> fields = body(SupplierFields.CODEC, SupplierFields.class,
                "What the registration writes");

        private Contract() {
            super(HttpMethod.PUT, "/suppliers/{supplierId}", "supplier",
                    "Changes a supplier (profile MANAGER)",
                    ActionAnswer.of(SupplierRow.CODEC, SupplierRow.class),
                    Api.Error.FORBIDDEN,
                    SupplierStructs.Error.SUPPLIER_NOT_FOUND,
                    SupplierStructs.Error.INVALID_NAME,
                    SupplierStructs.Error.CNPJ_INVALID,
                    SupplierStructs.Error.CNPJ_TAKEN,
                    SupplierStructs.Error.INVALID_CONTACT,
                    SupplierStructs.Error.INVALID_LEAD_DAYS);
        }

        @Override
        protected void write(ActionRequest request, SupplierUpdate action) {
            request.set(this.supplierId, action.supplierId());
            request.setBody(this.fields, action.fields());
        }

        @Override
        protected SupplierUpdate read(ActionRequest request) {
            return new SupplierUpdate()
                    .withSupplierId(request.get(this.supplierId))
                    .withFields(request.body(this.fields));
        }

        @Override
        protected Outcome outcome(ApiReply<SupplierRow> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
