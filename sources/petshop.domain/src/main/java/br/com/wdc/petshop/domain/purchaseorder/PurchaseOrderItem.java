package br.com.wdc.petshop.domain.purchaseorder;

import br.com.wdc.petshop.domain.product.Product;

/** An item of a purchase order: a child of the order, written with it. */
public class PurchaseOrderItem {

    private PurchaseOrder order;

    public PurchaseOrder order() {
        return order;
    }

    public PurchaseOrderItem withOrder(PurchaseOrder order) {
        this.order = order;
        return this;
    }

    /** Its place in the list, from 1. */
    private Integer position;

    public Integer position() {
        return position;
    }

    public PurchaseOrderItem withPosition(Integer position) {
        this.position = position;
        return this;
    }

    /** By key; no foreign key: a deleted product leaves the item pointing to no row. */
    private Product product;

    public Product product() {
        return product;
    }

    public PurchaseOrderItem withProduct(Product product) {
        this.product = product;
        return this;
    }

    private Integer quantity;

    public Integer quantity() {
        return quantity;
    }

    public PurchaseOrderItem withQuantity(Integer quantity) {
        this.quantity = quantity;
        return this;
    }

    /** The unit cost, in cents. */
    private Integer cost;

    public Integer cost() {
        return cost;
    }

    public PurchaseOrderItem withCost(Integer cost) {
        this.cost = cost;
        return this;
    }
}
