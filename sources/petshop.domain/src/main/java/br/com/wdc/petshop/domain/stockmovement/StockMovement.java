package br.com.wdc.petshop.domain.stockmovement;

import java.time.LocalDateTime;

import br.com.wdc.framework.commons.serialization.KeyedEntity;
import br.com.wdc.petshop.domain.product.Product;
import br.com.wdc.petshop.domain.unit.Unit;
import br.com.wdc.petshop.domain.user.User;

/** A movement of a product's stock in a unit: a receipt, a sale's output, an adjustment. */
public class StockMovement implements KeyedEntity {

    private Long id;

    public Long id() {
        return id;
    }

    public StockMovement withId(Long id) {
        this.id = id;
        return this;
    }

    /** By key; no foreign key: the product may be deleted. */
    private Product product;

    public Product product() {
        return product;
    }

    public StockMovement withProduct(Product product) {
        this.product = product;
        return this;
    }

    /** By key. */
    private Unit unit;

    public Unit unit() {
        return unit;
    }

    public StockMovement withUnit(Unit unit) {
        this.unit = unit;
        return this;
    }

    private StockMovementKind kind;

    public StockMovementKind kind() {
        return kind;
    }

    public StockMovement withKind(StockMovementKind kind) {
        this.kind = kind;
        return this;
    }

    /** Signed for an adjustment. */
    private Integer quantity;

    public Integer quantity() {
        return quantity;
    }

    public StockMovement withQuantity(Integer quantity) {
        this.quantity = quantity;
        return this;
    }

    /** The store's wall clock. */
    private LocalDateTime at;

    public LocalDateTime at() {
        return at;
    }

    public StockMovement withAt(LocalDateTime at) {
        this.at = at;
        return this;
    }

    /** Who made it, by key. */
    private User user;

    public User user() {
        return user;
    }

    public StockMovement withUser(User user) {
        this.user = user;
        return this;
    }

    @Override
    public Long key() {
        return id;
    }
}
