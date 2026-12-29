package br.com.wdc.petshop.api.impl.supplier;

import static br.com.wdc.framework.domain.projection.ProjectionValues.PV;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.petshop.api.impl.Blocks;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.supplier.SupplierStructs;
import br.com.wdc.petshop.api.supplier.SupplierStructs.OrderItemFields;
import br.com.wdc.petshop.domain.product.Product;
import br.com.wdc.petshop.domain.product.ProductCriteria;
import br.com.wdc.petshop.domain.product.ProductRepository;
import br.com.wdc.petshop.domain.purchaseorder.PurchaseOrderItem;
import br.com.wdc.petshop.domain.supplier.Supplier;

/** What a purchase order writes, read from what was sent: its items, each of the supplier's products. */
final class AuxPurchaseOrderFieldsReader {

    /** The largest quantity of an item. */
    static final int MAX_QUANTITY = 100_000;

    private final ProductRepository products;

    AuxPurchaseOrderFieldsReader(Repos repos) {
        this.products = repos.products();
    }

    /** The items an order writes: each of the supplier's products, its cost the product's when none is given. */
    List<PurchaseOrderItem> itemsOf(List<OrderItemFields> items, long supplierId) {
        var asked = items == null ? List.<OrderItemFields>of() : items;
        // the products of every item, in one query
        var named = new HashMap<Long, Product>();
        Blocks.ofKeys(asked.stream()
                .filter(item -> item != null && item.productId() != null)
                .map(OrderItemFields::productId)
                .distinct()
                .toList(),
                block -> this.products.fetch(new ProductCriteria()
                        .withProductId(productId -> productId.in(block))
                        .withProjection(new Product()
                                .withId(PV.i64)
                                .withName(PV.str)
                                .withCost(PV.i32)
                                .withSupplier(new Supplier().withId(PV.i64)))))
                .forEach(product -> named.put(product.id(), product));
        var out = new ArrayList<PurchaseOrderItem>();
        for (var item : asked) {
            out.add(itemOf(item, item == null || item.productId() == null ? null : named.get(item.productId()),
                    supplierId));
        }
        return List.copyOf(out);
    }

    /**
     * An item, {@code product} the one it names ({@code null}: none): a product of the supplier, 1 to
     * {@value #MAX_QUANTITY} of it, at a cost not negative.
     */
    private static PurchaseOrderItem itemOf(OrderItemFields item, Product product, long supplierId) {
        if (product == null) {
            throw new ApiException(SupplierStructs.Error.PRODUCT_MISSING);
        }
        if (product.supplier() == null || product.supplier()
                .id() != supplierId) {
            throw new ApiException(SupplierStructs.Error.PRODUCT_NOT_OF_SUPPLIER, Map.of("name", Objects
                    .requireNonNullElse(product.name(), "")));
        }
        var quantity = item.quantity();
        var cost = Objects.requireNonNullElse(item.cost(), Objects.requireNonNullElse(product.cost(), 0));
        if (quantity == null || quantity < 1 || quantity > MAX_QUANTITY || cost < 0) {
            throw new ApiException(SupplierStructs.Error.INVALID_QUANTITY);
        }
        return new PurchaseOrderItem()
                .withProduct(new Product().withId(product.id()))
                .withQuantity(quantity)
                .withCost(cost);
    }
}
