package br.com.wdc.petshop.api.impl.supplier;

import static br.com.wdc.framework.domain.projection.ProjectionValues.PV;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import br.com.wdc.petshop.api.impl.Codes;
import br.com.wdc.petshop.api.supplier.SupplierStructs.OrderItemRow;
import br.com.wdc.petshop.api.supplier.SupplierStructs.OrderRow;
import br.com.wdc.petshop.api.supplier.SupplierStructs;
import br.com.wdc.petshop.domain.product.Product;
import br.com.wdc.petshop.domain.purchaseorder.PurchaseOrder;
import br.com.wdc.petshop.domain.purchaseorder.PurchaseOrderItem;
import br.com.wdc.petshop.domain.purchaseorder.PurchaseOrderStatus;
import br.com.wdc.petshop.domain.supplier.Supplier;
import br.com.wdc.petshop.domain.unit.Unit;

/** A purchase order mapped: its projection and its row. */
final class AuxPurchaseOrderRows {

    static final DateTimeFormatter MINUTE = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

    /** The most items an order has, and the most orders a supplier lists. */
    static final int MOST = 1000;

    private AuxPurchaseOrderRows() {
    }

    static PurchaseOrder projection() {
        return new PurchaseOrder()
                .withId(PV.i64)
                .withSupplier(new Supplier().withId(PV.i64))
                .withUnit(new Unit().withId(PV.i64))
                .withStatus(PurchaseOrderStatus.DRAFT)
                .withItems(PV.singletonList(new PurchaseOrderItem()
                        .withProduct(new Product()
                                .withId(PV.i64)
                                .withName(PV.str)
                                .withSku(PV.str))
                        .withQuantity(PV.i32)
                        .withCost(PV.i32), null))
                .withCreatedAt(LocalDateTime.MIN);
    }

    static OrderRow rowOf(PurchaseOrder order) {
        var items = order.items() == null ? List.<PurchaseOrderItem>of() : order.items();
        var rows = items.stream()
                .map(item -> new OrderItemRow(item.product() == null ? null
                        : item.product()
                                .id(),
                        item.product() == null || item.product()
                                .name() == null ? ""
                                        : item.product()
                                                .name(),
                        item.product() == null || item.product()
                                .sku() == null ? ""
                                        : item.product()
                                                .sku(),
                        item.quantity(), item.cost()))
                .toList();
        var total = rows.stream()
                .mapToInt(item -> item.quantity() * item.cost())
                .sum();
        return new OrderRow(order.id(), order.supplier() == null ? null
                : order.supplier()
                        .id(),
                order.unit() == null ? null
                        : order.unit()
                                .id(),
                Codes.as(SupplierStructs.PurchaseOrderStatus.class, order.status()),
                rows, total, order.createdAt() == null ? "" : MINUTE.format(order.createdAt()));
    }

}
