package br.com.wdc.petshop.api.impl.supplier;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.supplier.SupplierStructs.SupplierRow;
import br.com.wdc.petshop.api.supplier.SupplierUpdate;
import br.com.wdc.petshop.domain.supplier.Supplier;

/** Changes a supplier's registration: every field. */
public final class SupplierUpdateImpl implements ApiImpl<SupplierUpdate, SupplierRow> {

    @Override
    public SupplierRow run(SupplierUpdate action, ApiContext context) {
        var repos = Repos.of(context);
        context.requireRole(SupplierUpdate.ROLES);
        var suppliers = repos.suppliers();
        var projection = AuxSupplierRows.projection();
        var current = suppliers
                .fetchById(new AuxSupplierLookup(repos).require(action.supplierId()), projection);
        var changed = new AuxSupplierFieldsReader(repos).read(action.fields(),
                new Supplier().withId(current.id()));
        suppliers.update(changed, current, projection);
        return new AuxSupplierLookup(repos).row(current.id());
    }
}
