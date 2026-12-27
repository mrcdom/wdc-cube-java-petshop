package br.com.wdc.petshop.domain.supplier;

import java.util.List;

import br.com.wdc.framework.commons.serialization.KeyedEntity;
import br.com.wdc.petshop.domain.product.Product;
import br.com.wdc.petshop.domain.purchaseorder.PurchaseOrder;

/** A supplier of the products. */
public class Supplier implements KeyedEntity {

    private Long id;

    public Long id() {
        return id;
    }

    public Supplier withId(Long id) {
        this.id = id;
        return this;
    }

    private String name;

    public String name() {
        return name;
    }

    public Supplier withName(String name) {
        this.name = name;
        return this;
    }

    /** Digits only. */
    private String cnpj;

    public String cnpj() {
        return cnpj;
    }

    public Supplier withCnpj(String cnpj) {
        this.cnpj = cnpj;
        return this;
    }

    /** In order (owned: written with the supplier). */
    private List<SupplierContact> contacts;

    public List<SupplierContact> contacts() {
        return contacts;
    }

    public Supplier withContacts(List<SupplierContact> contacts) {
        this.contacts = contacts;
        return this;
    }

    /** How many days an order takes to arrive. */
    private Integer leadDays;

    public Integer leadDays() {
        return leadDays;
    }

    public Supplier withLeadDays(Integer leadDays) {
        this.leadDays = leadDays;
        return this;
    }

    /** The products it supplies. */
    private List<Product> products;

    public List<Product> products() {
        return products;
    }

    public Supplier withProducts(List<Product> products) {
        this.products = products;
        return this;
    }

    /** Derived, read-only: how many products it supplies. */
    private Integer productCount;

    public Integer productCount() {
        return productCount;
    }

    public Supplier withProductCount(Integer productCount) {
        this.productCount = productCount;
        return this;
    }

    /** Its purchase orders. */
    private List<PurchaseOrder> orders;

    public List<PurchaseOrder> orders() {
        return orders;
    }

    public Supplier withOrders(List<PurchaseOrder> orders) {
        this.orders = orders;
        return this;
    }

    /** Derived, read-only: how many of its purchase orders are not received yet. */
    private Integer openOrderCount;

    public Integer openOrderCount() {
        return openOrderCount;
    }

    public Supplier withOpenOrderCount(Integer openOrderCount) {
        this.openOrderCount = openOrderCount;
        return this;
    }

    @Override
    public Long key() {
        return id;
    }
}
