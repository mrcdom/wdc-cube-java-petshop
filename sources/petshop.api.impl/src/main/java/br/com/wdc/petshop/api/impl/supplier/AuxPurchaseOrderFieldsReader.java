package br.com.wdc.petshop.api.impl.supplier;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.supplier.SupplierStructs;
import br.com.wdc.petshop.api.supplier.SupplierStructs.OrderItemFields;
import br.com.wdc.petshop.domain.PetshopAmbient;
import br.com.wdc.petshop.domain.product.Product;
import br.com.wdc.petshop.domain.product.ProductRepository;
import br.com.wdc.petshop.domain.purchaseorder.PurchaseOrderItem;
import br.com.wdc.petshop.domain.supplier.Supplier;

/** What a purchase order writes, read from what was sent: its items, each of the supplier's products. */
final class AuxPurchaseOrderFieldsReader {

    /** The largest quantity of an item. */
    static final int MAX_QUANTITY = 100_000;

    private final ProductRepository products;

    AuxPurchaseOrderFieldsReader(PetshopAmbient ambient) {
        this.products = ProductRepository.BEAN.get()
                .with(ambient);
    }

    /** The items an order writes: each of the supplier's products, its cost the product's when none is given. */
    List<PurchaseOrderItem> itemsOf(List<OrderItemFields> items, long supplierId) {
        var pv = ProjectionValues.INSTANCE;
        var out = new ArrayList<PurchaseOrderItem>();
        for (var item : items == null ? List.<OrderItemFields>of() : items) {
            var product = item == null || item.productId() == null ? null
                    : this.products.fetchById(item.productId(), new Product().withId(pv.i64)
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
            var cost = Objects.requireNonNullElse(item.cost(), Objects.requireNonNullElse(product.cost(), 0));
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
