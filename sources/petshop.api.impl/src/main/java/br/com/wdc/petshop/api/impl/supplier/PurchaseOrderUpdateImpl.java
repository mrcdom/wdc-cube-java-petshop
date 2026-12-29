package br.com.wdc.petshop.api.impl.supplier;

import static br.com.wdc.framework.domain.projection.ProjectionValues.PV;

import java.util.Objects;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.api.server.ApiCall;
import br.com.wdc.petshop.api.impl.Codes;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.impl.stock.AuxStockMovement;
import br.com.wdc.petshop.api.supplier.PurchaseOrderUpdate;
import br.com.wdc.petshop.api.supplier.SupplierStructs.OrderRow;
import br.com.wdc.petshop.api.supplier.SupplierStructs;
import br.com.wdc.petshop.domain.product.Product;
import br.com.wdc.petshop.domain.purchaseorder.PurchaseOrder;
import br.com.wdc.petshop.domain.purchaseorder.PurchaseOrderItem;
import br.com.wdc.petshop.domain.purchaseorder.PurchaseOrderStatus;
import br.com.wdc.petshop.domain.stockmovement.StockMovementKind;

/**
 * Changes a purchase order: its status only moves forward, its items change only in a draft; once received, its items
 * go into the stock of its unit (a movement in for each).
 */
public final class PurchaseOrderUpdateImpl implements ApiCall<PurchaseOrderUpdate, OrderRow> {

    private final ApiContext context;

    private final Repos repos;

    PurchaseOrderUpdateImpl(ApiContext context) {
        this.context = context;
        this.repos = Repos.of(context);
    }

    @Override
    public OrderRow run(PurchaseOrderUpdate action) {
        this.context.requireRole(PurchaseOrderUpdate.ROLES);
        var supplierId = new AuxSupplierLookup(this.repos).require(action.supplierId());
        var orders = this.repos.purchaseOrders();
        var current = action.orderId() == null ? null
                : orders.fetchById(action.orderId(), AuxPurchaseOrderRows.projection());
        if (current == null || !Objects.equals(current.supplier()
                .id(), supplierId)) {
            throw new ApiException(SupplierStructs.Error.ORDER_NOT_FOUND);
        }
        var changes = action.changes();
        var status = current.status();
        if (changes != null && changes.status() != null) {
            status = Codes.as(PurchaseOrderStatus.class, changes.status());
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
            items = new AuxPurchaseOrderFieldsReader(this.repos).itemsOf(changes.items(), supplierId);
        }
        if (status == PurchaseOrderStatus.RECEIVED && current.status() != PurchaseOrderStatus.RECEIVED) {
            for (var item : items) {
                new AuxStockMovement(this.context).move(item.product()
                        .id(),
                        current.unit()
                                .id(),
                        StockMovementKind.IN, item.quantity());
            }
        }
        var saved = new PurchaseOrder()
                .withId(current.id())
                .withStatus(status)
                .withItems(items.stream()
                        .map(item -> new PurchaseOrderItem()
                                .withProduct(new Product().withId(item.product()
                                        .id()))
                                .withQuantity(item.quantity())
                                .withCost(item.cost()))
                        .toList());
        orders.update(saved, current, changeProjection());
        return AuxPurchaseOrderRows.rowOf(orders.fetchById(current.id(), AuxPurchaseOrderRows.projection()));
    }

    /** What an order's change writes: its status and its items. */
    private static PurchaseOrder changeProjection() {
        return new PurchaseOrder()
                .withId(PV.i64)
                .withStatus(PurchaseOrderStatus.DRAFT)
                .withItems(PV.singletonList(new PurchaseOrderItem()
                        .withProduct(new Product().withId(PV.i64))
                        .withQuantity(PV.i32)
                        .withCost(PV.i32), null));
    }
}
