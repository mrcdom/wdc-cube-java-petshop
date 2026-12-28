package br.com.wdc.petshop.api.impl.supplier;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.supplier.SupplierStructs.SupplierRow;
import br.com.wdc.petshop.api.supplier.SupplierUpdate;
import br.com.wdc.petshop.domain.supplier.Supplier;
import br.com.wdc.petshop.domain.supplier.SupplierRepository;

/** Changes a supplier's registration: every field. */
public final class SupplierUpdateImpl implements ApiImpl<SupplierUpdate, SupplierRow> {

    @Override
    public SupplierRow run(SupplierUpdate action, ApiContext context) {
        context.requireRole(SupplierUpdate.ROLES);
        var suppliers = SupplierRepository.BEAN.get()
                .with(PetshopAmbients.of(context));
        var projection = AuxSupplierRows.projection();
        var current = suppliers
                .fetchById(new AuxSupplierLookup(PetshopAmbients.of(context)).require(action.supplierId()), projection);
        var changed = new AuxSupplierFieldsReader(PetshopAmbients.of(context)).read(action.fields(),
                new Supplier().withId(current.id()));
        suppliers.update(changed, current, projection);
        return new AuxSupplierLookup(PetshopAmbients.of(context)).row(current.id());
    }
}
