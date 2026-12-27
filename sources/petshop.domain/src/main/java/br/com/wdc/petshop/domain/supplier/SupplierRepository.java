package br.com.wdc.petshop.domain.supplier;

import java.util.concurrent.atomic.AtomicReference;

import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.framework.domain.repository.Repository;
import br.com.wdc.petshop.domain.AmbientRepository;

/**
 * The suppliers. The contacts are owned: an insert writes them, an update rewrites them when projected and changed, a
 * delete takes them along. The product count and the open order count are derived (read-only). Without ordering, by key. A delete needs a
 * criterion; the caller checks the products and the purchase orders first.
 */
public interface SupplierRepository
        extends Repository<Supplier, SupplierCriteria, Long>, AmbientRepository<SupplierRepository> {

    AtomicReference<SupplierRepository> BEAN = new AtomicReference<>();

    @Override
    default Supplier newProjection() {
        var pv = ProjectionValues.INSTANCE;
        return new Supplier()
                .withId(pv.i64)
                .withName(pv.str)
                .withCnpj(pv.str)
                .withLeadDays(pv.i32);
    }

    @Override
    default Supplier fetchById(Long supplierId, Supplier projection) {
        if (supplierId == null) {
            return null;
        }
        var found = fetch(new SupplierCriteria()
                .withSupplierId(supplierId)
                .withProjection(projection != null ? projection : newProjection()), 0, 1);
        return found.isEmpty() ? null : found.get(0);
    }
}
