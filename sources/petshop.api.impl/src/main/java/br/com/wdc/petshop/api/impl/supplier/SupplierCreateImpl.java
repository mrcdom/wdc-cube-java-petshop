package br.com.wdc.petshop.api.impl.supplier;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.supplier.SupplierCreate;
import br.com.wdc.petshop.api.supplier.SupplierStructs.SupplierRow;
import br.com.wdc.petshop.domain.supplier.Supplier;

/** Registers a supplier. */
public final class SupplierCreateImpl implements ApiCall<SupplierCreate, SupplierRow> {

    private final ApiContext context;

    private final Repos repos;

    SupplierCreateImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public SupplierRow run(SupplierCreate action) {
        this.context.requireRole(SupplierCreate.ROLES);
        var suppliers = this.repos.suppliers();
        var supplier = new AuxSupplierFieldsReader(this.repos).read(action.fields(), new Supplier());
        suppliers.insert(supplier);
        return new AuxSupplierLookup(this.repos).row(supplier.id());
    }
}
