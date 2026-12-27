package br.com.wdc.petshop.api.impl.supplier;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.supplier.SupplierStructs;
import br.com.wdc.petshop.api.supplier.SupplierStructs.OrderItemFields;
import br.com.wdc.petshop.api.supplier.SupplierStructs.OrderItemRow;
import br.com.wdc.petshop.api.supplier.SupplierStructs.OrderRow;
import br.com.wdc.petshop.domain.PetshopAmbient;
import br.com.wdc.petshop.domain.product.Product;
import br.com.wdc.petshop.domain.product.ProductRepository;
import br.com.wdc.petshop.domain.purchaseorder.PurchaseOrder;
import br.com.wdc.petshop.domain.purchaseorder.PurchaseOrderItem;
import br.com.wdc.petshop.domain.purchaseorder.PurchaseOrderStatus;
import br.com.wdc.petshop.domain.supplier.Supplier;
import br.com.wdc.petshop.domain.unit.Unit;

/** A purchase order as the actions answer it, and the items an order writes. */
final class PurchaseOrders {

    static final DateTimeFormatter MINUTE = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

    /** The most items an order has, and the most orders a supplier lists. */
    static final int MOST = 1000;

    /** The largest quantity of an item. */
    static final int MAX_QUANTITY = 100_000;

    private PurchaseOrders() {
    }

    static PurchaseOrder projection() {
        var pv = ProjectionValues.INSTANCE;
        return new PurchaseOrder().withId(pv.i64)
                .withSupplier(new Supplier().withId(pv.i64))
                .withUnit(new Unit().withId(pv.i64))
                .withStatus(PurchaseOrderStatus.DRAFT)
                .withItems(pv.singletonList(new PurchaseOrderItem().withProduct(new Product().withId(pv.i64)
                        .withName(pv.str)
                        .withSku(pv.str))
                        .withQuantity(pv.i32)
                        .withCost(pv.i32), null))
                .withCreatedAt(LocalDateTime.MIN);
    }

    static OrderRow rowOf(PurchaseOrder order) {
        var items = order.items() == null ? List.<PurchaseOrderItem>of() : order.items();
        var rows = items.stream()
                .map(item -> new OrderItemRow(item.product() == null ? null : item.product()
                        .id(), item.product() == null || item.product()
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
        return new OrderRow(order.id(), order.supplier() == null ? null : order.supplier()
                .id(), order.unit() == null ? null : order.unit()
                        .id(),
                order.status()
                        .name(),
                rows, total, order.createdAt() == null ? "" : MINUTE.format(order.createdAt()));
    }

    /** The items an order writes: each of the supplier's products, its cost the product's when none is given. */
    static List<PurchaseOrderItem> read(List<OrderItemFields> items, long supplierId, PetshopAmbient ambient) {
        var products = ProductRepository.BEAN.get()
                .with(ambient);
        var pv = ProjectionValues.INSTANCE;
        var out = new ArrayList<PurchaseOrderItem>();
        for (var item : items == null ? List.<OrderItemFields>of() : items) {
            var product = item == null || item.productId() == null ? null
                    : products.fetchById(item.productId(), new Product().withId(pv.i64)
                            .withName(pv.str)
                            .withCost(pv.i32)
                            .withSupplier(new Supplier().withId(pv.i64)));
            if (product == null) {
                throw new ApiException(SupplierStructs.Error.PRODUCT_MISSING);
            }
            if (product.supplier() == null || product.supplier()
                    .id() != supplierId) {
                throw new ApiException(SupplierStructs.Error.PRODUCT_NOT_OF_SUPPLIER, Map.of("name", product
                        .name() == null ? "" : product.name()));
            }
            var quantity = item.quantity();
            var cost = item.cost() != null ? item.cost() : product.cost() == null ? 0 : product.cost();
            if (quantity == null || quantity < 1 || quantity > MAX_QUANTITY || cost < 0) {
                throw new ApiException(SupplierStructs.Error.INVALID_QUANTITY);
            }
            out.add(new PurchaseOrderItem().withProduct(new Product().withId(product.id()))
                    .withQuantity(quantity)
                    .withCost(cost));
        }
        return List.copyOf(out);
    }
}
