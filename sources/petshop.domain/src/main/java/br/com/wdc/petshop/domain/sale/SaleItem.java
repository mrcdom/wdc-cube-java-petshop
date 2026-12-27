package br.com.wdc.petshop.domain.sale;

import br.com.wdc.petshop.domain.product.Product;
import br.com.wdc.petshop.domain.service.Service;

/** An item of a sale: a child of the sale, written with it. */
public class SaleItem {

    private Sale sale;

    public Sale sale() {
        return sale;
    }

    public SaleItem withSale(Sale sale) {
        this.sale = sale;
        return this;
    }

    /** Its place in the list, from 1. */
    private Integer position;

    public Integer position() {
        return position;
    }

    public SaleItem withPosition(Integer position) {
        this.position = position;
        return this;
    }

    private SaleItemKind kind;

    public SaleItemKind kind() {
        return kind;
    }

    public SaleItem withKind(SaleItemKind kind) {
        this.kind = kind;
        return this;
    }

    /** The product or the service, by {@code kind}; no foreign key. */
    private Long refId;

    public Long refId() {
        return refId;
    }

    public SaleItem withRefId(Long refId) {
        this.refId = refId;
        return this;
    }

    /** When {@code kind} is {@code PRODUCT}; absent when the product is gone. */
    private Product product;

    public Product product() {
        return product;
    }

    public SaleItem withProduct(Product product) {
        this.product = product;
        return this;
    }

    /** When {@code kind} is {@code SERVICE}; absent when the service is gone. */
    private Service service;

    public Service service() {
        return service;
    }

    public SaleItem withService(Service service) {
        this.service = service;
        return this;
    }

    private Integer quantity;

    public Integer quantity() {
        return quantity;
    }

    public SaleItem withQuantity(Integer quantity) {
        this.quantity = quantity;
        return this;
    }

    /** The unit price, in cents. */
    private Integer price;

    public Integer price() {
        return price;
    }

    public SaleItem withPrice(Integer price) {
        this.price = price;
        return this;
    }

    /** The line's discount, in cents. */
    private Integer discount;

    public Integer discount() {
        return discount;
    }

    public SaleItem withDiscount(Integer discount) {
        this.discount = discount;
        return this;
    }
}
