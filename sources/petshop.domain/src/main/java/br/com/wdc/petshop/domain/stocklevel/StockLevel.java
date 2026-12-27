package br.com.wdc.petshop.domain.stocklevel;

import java.time.LocalDate;

import br.com.wdc.framework.commons.serialization.KeyedEntity;
import br.com.wdc.petshop.domain.product.Product;
import br.com.wdc.petshop.domain.unit.Unit;

/** The stock of a product in a unit. Key: product and unit. */
public class StockLevel implements KeyedEntity {

    /** By key. */
    private Product product;

    public Product product() {
        return product;
    }

    public StockLevel withProduct(Product product) {
        this.product = product;
        return this;
    }

    /** By key. */
    private Unit unit;

    public Unit unit() {
        return unit;
    }

    public StockLevel withUnit(Unit unit) {
        this.unit = unit;
        return this;
    }

    /** May be negative. */
    private Integer quantity;

    public Integer quantity() {
        return quantity;
    }

    public StockLevel withQuantity(Integer quantity) {
        this.quantity = quantity;
        return this;
    }

    private Integer minimum;

    public Integer minimum() {
        return minimum;
    }

    public StockLevel withMinimum(Integer minimum) {
        this.minimum = minimum;
        return this;
    }

    /** Empty when none. */
    private String batch;

    public String batch() {
        return batch;
    }

    public StockLevel withBatch(String batch) {
        this.batch = batch;
        return this;
    }

    /** {@code null} when none. */
    private LocalDate expires;

    public LocalDate expires() {
        return expires;
    }

    public StockLevel withExpires(LocalDate expires) {
        this.expires = expires;
        return this;
    }

    /** Product and unit; {@code null} while either is missing. */
    @Override
    public StockLevelKey key() {
        return product == null || product.id() == null || unit == null || unit.id() == null ? null
                : new StockLevelKey(product.id(), unit.id());
    }
}
