package br.com.wdc.petshop.api.impl.supplier;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.supplier.SupplierCreate;
import br.com.wdc.petshop.api.supplier.SupplierStructs.SupplierRow;
import br.com.wdc.petshop.domain.supplier.Supplier;
import br.com.wdc.petshop.domain.supplier.SupplierRepository;

/** Registers a supplier. */
public final class SupplierCreateImpl implements ApiImpl<SupplierCreate, SupplierRow> {

    @Override
    public SupplierRow run(SupplierCreate action, ApiContext context) {
        context.requireRole(SupplierCreate.ROLES);
        var suppliers = SupplierRepository.BEAN.get()
                .with(PetshopAmbients.of(context));
        var supplier = new AuxSupplierFieldsReader(PetshopAmbients.of(context)).read(action.fields(), new Supplier());
        suppliers.insert(supplier);
        return new AuxSupplierLookup(PetshopAmbients.of(context)).row(supplier.id());
    }
}
