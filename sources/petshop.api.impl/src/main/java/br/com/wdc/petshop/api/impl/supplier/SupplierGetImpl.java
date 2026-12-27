package br.com.wdc.petshop.api.impl.supplier;

import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.supplier.SupplierGet;
import br.com.wdc.petshop.api.supplier.SupplierStructs.SupplierRow;
import br.com.wdc.petshop.domain.supplier.SupplierRepository;

/** A supplier, for any member of the staff. */
public final class SupplierGetImpl implements ApiImpl<SupplierGet, SupplierRow> {

    @Override
    public SupplierRow run(SupplierGet action, ApiContext context) {
        context.requireUser();
        return SupplierRows.find(SupplierRepository.BEAN.get()
                .with(PetshopAmbients.of(context)), action.supplierId());
    }
}
