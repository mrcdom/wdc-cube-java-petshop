package br.com.wdc.petshop.api.supplier;

import java.util.Set;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionBody;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.Api;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.petshop.api.supplier.SupplierStructs.SupplierFields;
import br.com.wdc.petshop.api.supplier.SupplierStructs.SupplierRow;
import br.com.wdc.petshop.api.user.UserStructs.Profile;

/** Registers a supplier (profile MANAGER): a valid CNPJ no other supplier has. */
public final class SupplierCreate implements ApiAction<SupplierCreate.Outcome> {

    /** Who may carry it out. */
    public static final Set<String> ROLES = Profile.roles(SupplierStructs.WRITERS);

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final SupplierFields fields;

    public SupplierCreate() {
        this(null);
    }

    private SupplierCreate(SupplierFields fields) {
        this.fields = fields;
    }

    /** What the registration writes. */
    public SupplierCreate withFields(SupplierFields fields) {
        return new SupplierCreate(fields);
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
     * @param supplier the supplier registered
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(SupplierRow supplier, ApiTiming timing) {
    }

    /** {@code POST /suppliers}. */
    public static final class Contract extends ActionContract<SupplierCreate, SupplierRow, Outcome> {

        private final ActionBody<SupplierFields> fields = body(SupplierFields.CODEC, SupplierFields.class,
                "What the registration writes");

        private Contract() {
            super(HttpMethod.POST, "/suppliers", "supplier",
                    "Registers a supplier (profile MANAGER)",
                    ActionAnswer.of(SupplierRow.CODEC, SupplierRow.class),
                    Api.Error.FORBIDDEN,
                    SupplierStructs.Error.INVALID_NAME,
                    SupplierStructs.Error.CNPJ_INVALID,
                    SupplierStructs.Error.CNPJ_TAKEN,
                    SupplierStructs.Error.INVALID_CONTACT,
                    SupplierStructs.Error.INVALID_LEAD_DAYS);
        }

        @Override
        protected void write(ActionRequest request, SupplierCreate action) {
            request.setBody(this.fields, action.fields());
        }

        @Override
        protected SupplierCreate read(ActionRequest request) {
            return new SupplierCreate()
                    .withFields(request.body(this.fields));
        }

        @Override
        protected Outcome outcome(ApiReply<SupplierRow> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
