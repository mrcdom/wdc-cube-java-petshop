package br.com.wdc.petshop.api.impl.supplier;

import java.util.Objects;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiImpl;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.impl.PetshopAmbients;
import br.com.wdc.petshop.api.impl.stock.StockMoves;
import br.com.wdc.petshop.api.supplier.PurchaseOrderUpdate;
import br.com.wdc.petshop.api.supplier.SupplierStructs;
import br.com.wdc.petshop.api.supplier.SupplierStructs.OrderRow;
import br.com.wdc.petshop.domain.product.Product;
import br.com.wdc.petshop.domain.purchaseorder.PurchaseOrder;
import br.com.wdc.petshop.domain.purchaseorder.PurchaseOrderItem;
import br.com.wdc.petshop.domain.purchaseorder.PurchaseOrderRepository;
import br.com.wdc.petshop.domain.purchaseorder.PurchaseOrderStatus;
import br.com.wdc.petshop.domain.stockmovement.StockMovementKind;
import br.com.wdc.petshop.domain.supplier.SupplierRepository;

/**
 * Changes a purchase order: its status only moves forward, its items change only in a draft; once received, its items
 * go into the stock of its unit (a movement in for each).
 */
public final class PurchaseOrderUpdateImpl implements ApiImpl<PurchaseOrderUpdate, OrderRow> {

    @Override
    public OrderRow run(PurchaseOrderUpdate action, ApiContext context) {
        context.requireRole(PurchaseOrderUpdate.ROLES);
        var ambient = PetshopAmbients.of(context);
        var supplierId = SupplierRows.require(SupplierRepository.BEAN.get()
                .with(ambient), action.supplierId());
        var orders = PurchaseOrderRepository.BEAN.get()
                .with(ambient);
        var current = action.orderId() == null ? null : orders.fetchById(action.orderId(), PurchaseOrders.projection());
        if (current == null || !Objects.equals(current.supplier()
                .id(), supplierId)) {
            throw new ApiException(SupplierStructs.Error.ORDER_NOT_FOUND);
        }
        var changes = action.changes();
        var status = current.status();
        if (changes != null && changes.status() != null) {
            try {
                status = PurchaseOrderStatus.valueOf(changes.status());
            } catch (IllegalArgumentException wrong) {
                throw new ApiException(SupplierStructs.Error.ORDER_BACK);
            }
        }
        if (status.ordinal() < current.status()
                .ordinal()) {
            throw new ApiException(SupplierStructs.Error.ORDER_BACK);
        }
        var items = current.items();
        if (changes != null && changes.items() != null) {
            if (current.status() != PurchaseOrderStatus.DRAFT) {
                throw new ApiException(SupplierStructs.Error.ORDER_ITEMS);
            }
            items = PurchaseOrders.read(changes.items(), supplierId, ambient);
        }
        if (status == PurchaseOrderStatus.RECEIVED && current.status() != PurchaseOrderStatus.RECEIVED) {
            for (var item : items) {
                StockMoves.move(item.product()
                        .id(), current.unit()
                                .id(),
                        StockMovementKind.IN, item.quantity(), context, ambient);
            }
        }
        var pv = ProjectionValues.INSTANCE;
        var saved = new PurchaseOrder().withId(current.id())
                .withStatus(status)
                .withItems(items.stream()
                        .map(item -> new PurchaseOrderItem().withProduct(new Product().withId(item.product()
                                .id()))
                                .withQuantity(item.quantity())
                                .withCost(item.cost()))
                        .toList());
        orders.update(saved, current, new PurchaseOrder().withId(pv.i64)
                .withStatus(PurchaseOrderStatus.DRAFT)
                .withItems(pv.singletonList(new PurchaseOrderItem().withProduct(new Product().withId(pv.i64))
                        .withQuantity(pv.i32)
                        .withCost(pv.i32), null)));
        return PurchaseOrders.rowOf(orders.fetchById(current.id(), PurchaseOrders.projection()));
    }
}
