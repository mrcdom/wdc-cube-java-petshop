package br.com.wdc.petshop.domain.purchaseorder;

import static br.com.wdc.framework.domain.projection.ProjectionValues.PV;

import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicReference;

import br.com.wdc.framework.domain.repository.Repository;
import br.com.wdc.petshop.domain.AmbientRepository;
import br.com.wdc.petshop.domain.supplier.Supplier;
import br.com.wdc.petshop.domain.unit.Unit;

/**
 * The purchase orders. The items are owned: an insert writes them, an update rewrites them when projected and changed,
 * a delete takes them along. By key; {@code MOST_RECENT_FIRST}: by creation, descending. A delete needs a criterion.
 */
public interface PurchaseOrderRepository
        extends Repository<PurchaseOrder, PurchaseOrderCriteria, Long>, AmbientRepository<PurchaseOrderRepository> {

    AtomicReference<PurchaseOrderRepository> BEAN = new AtomicReference<>();

    @Override
    default PurchaseOrder newProjection() {
        return new PurchaseOrder()
                .withId(PV.i64)
                .withSupplier(new Supplier().withId(PV.i64))
                .withUnit(new Unit().withId(PV.i64))
                .withStatus(PurchaseOrderStatus.DRAFT)
                .withCreatedAt(LocalDateTime.MIN);
    }

    @Override
    default PurchaseOrder fetchById(Long orderId, PurchaseOrder projection) {
        if (orderId == null) {
            return null;
        }
        var found = fetch(new PurchaseOrderCriteria()
                .withOrderId(orderId)
                .withProjection(projection != null ? projection : newProjection()), 0, 1);
        return found.isEmpty() ? null : found.get(0);
    }
}
