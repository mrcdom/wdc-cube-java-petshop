package br.com.wdc.petshop.api.impl.supplier;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.supplier.SupplierCreate;
import br.com.wdc.petshop.api.supplier.SupplierStructs.SupplierRow;
import br.com.wdc.petshop.domain.supplier.Supplier;

/** Registers a supplier. */
public final class SupplierCreateImpl implements ApiImpl<SupplierCreate, SupplierRow> {

    @Override
    public SupplierRow run(SupplierCreate action, ApiContext context) {
        var repos = Repos.of(context);
        context.requireRole(SupplierCreate.ROLES);
        var suppliers = repos.suppliers();
        var supplier = new AuxSupplierFieldsReader(repos).read(action.fields(), new Supplier());
        suppliers.insert(supplier);
        return new AuxSupplierLookup(repos).row(supplier.id());
    }
}
