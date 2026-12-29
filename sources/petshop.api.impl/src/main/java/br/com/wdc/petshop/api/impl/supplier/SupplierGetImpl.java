package br.com.wdc.petshop.api.impl.supplier;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.supplier.SupplierGet;
import br.com.wdc.petshop.api.supplier.SupplierStructs.SupplierRow;

/** A supplier, for any member of the staff. */
public final class SupplierGetImpl implements ApiCall<SupplierGet, SupplierRow> {

    private final ApiContext context;

    private final Repos repos;

    SupplierGetImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public SupplierRow run(SupplierGet action) {
        this.context.requireUser();
        return new AuxSupplierLookup(this.repos).row(action.supplierId());
    }
}
