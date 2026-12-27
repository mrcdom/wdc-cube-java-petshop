package br.com.wdc.petshop.api.impl.supplier;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.impl.UserUnits;
import br.com.wdc.petshop.api.supplier.PurchaseOrderCreate;
import br.com.wdc.petshop.api.supplier.SupplierStructs;
import br.com.wdc.petshop.api.supplier.SupplierStructs.OrderRow;
import br.com.wdc.petshop.domain.purchaseorder.PurchaseOrder;
import br.com.wdc.petshop.domain.purchaseorder.PurchaseOrderRepository;
import br.com.wdc.petshop.domain.purchaseorder.PurchaseOrderStatus;
import br.com.wdc.petshop.domain.supplier.Supplier;
import br.com.wdc.petshop.domain.supplier.SupplierRepository;
import br.com.wdc.petshop.domain.unit.Unit;

/** A draft purchase order, made now, for one of the caller's units. */
public final class PurchaseOrderCreateImpl implements ApiImpl<PurchaseOrderCreate, OrderRow> {

    @Override
    public OrderRow run(PurchaseOrderCreate action, ApiContext context) {
        context.requireRole(PurchaseOrderCreate.ROLES);
        var ambient = PetshopAmbients.of(context);
        var supplierId = SupplierRows.require(SupplierRepository.BEAN.get()
                .with(ambient), action.supplierId());
        var order = action.order();
        var unitId = order == null ? null : order.unitId();
        if (unitId == null || !UserUnits.of(context)
                .contains(unitId)) {
            throw new ApiException(SupplierStructs.Error.UNIT_MISSING);
        }
        var orders = PurchaseOrderRepository.BEAN.get()
                .with(ambient);
        var made = new PurchaseOrder().withSupplier(new Supplier().withId(supplierId))
                .withUnit(new Unit().withId(unitId))
                .withStatus(PurchaseOrderStatus.DRAFT)
                .withItems(PurchaseOrders.read(order.items(), supplierId, ambient))
                .withCreatedAt(LocalDateTime.now(context.clock())
                        .truncatedTo(ChronoUnit.SECONDS));
        orders.insert(made);
        return PurchaseOrders.rowOf(orders.fetchById(made.id(), PurchaseOrders.projection()));
    }
}
