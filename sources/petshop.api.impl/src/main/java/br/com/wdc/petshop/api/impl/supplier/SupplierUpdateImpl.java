package br.com.wdc.petshop.api.impl.supplier;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.supplier.SupplierStructs.SupplierRow;
import br.com.wdc.petshop.api.supplier.SupplierUpdate;
import br.com.wdc.petshop.domain.supplier.Supplier;

/** Changes a supplier's registration: every field. */
public final class SupplierUpdateImpl implements ApiCall<SupplierUpdate, SupplierRow> {

    private final ApiContext context;

    private final Repos repos;

    SupplierUpdateImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public SupplierRow run(SupplierUpdate action) {
        this.context.requireRole(SupplierUpdate.ROLES);
        var suppliers = this.repos.suppliers();
        var projection = AuxSupplierRows.projection();
        var current = suppliers
                .fetchById(new AuxSupplierLookup(this.repos).require(action.supplierId()), projection);
        var changed = new AuxSupplierFieldsReader(this.repos).read(action.fields(),
                new Supplier().withId(current.id()));
        suppliers.update(changed, current, projection);
        return new AuxSupplierLookup(this.repos).row(current.id());
    }
}
