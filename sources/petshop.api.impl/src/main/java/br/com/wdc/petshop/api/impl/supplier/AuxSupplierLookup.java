package br.com.wdc.petshop.api.impl.supplier;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.petshop.api.supplier.SupplierStructs;
import br.com.wdc.petshop.api.supplier.SupplierStructs.SupplierRow;
import br.com.wdc.petshop.domain.PetshopAmbient;
import br.com.wdc.petshop.domain.supplier.SupplierCriteria;
import br.com.wdc.petshop.domain.supplier.SupplierRepository;

/** Finds a supplier, in the request's ambient; {@code SUPPLIER_NOT_FOUND} when there is none. */
final class AuxSupplierLookup {

    private final SupplierRepository suppliers;

    AuxSupplierLookup(PetshopAmbient ambient) {
        this.suppliers = SupplierRepository.BEAN.get()
                .with(ambient);
    }

    /** The supplier's key, when there is such a supplier; {@code SUPPLIER_NOT_FOUND} otherwise. */
    long require(Long supplierId) {
        if (supplierId == null || this.suppliers.count(new SupplierCriteria().withSupplierId(supplierId)) == 0) {
            throw new ApiException(SupplierStructs.Error.SUPPLIER_NOT_FOUND);
        }
        return supplierId;
    }

    /** The supplier's row; {@code SUPPLIER_NOT_FOUND} when there is no such supplier. */
    SupplierRow row(Long supplierId) {
        var supplier = supplierId == null ? null : this.suppliers.fetchById(supplierId, AuxSupplierRows.projection());
        if (supplier == null) {
            throw new ApiException(SupplierStructs.Error.SUPPLIER_NOT_FOUND);
        }
        return AuxSupplierRows.rowOf(supplier);
    }
}
