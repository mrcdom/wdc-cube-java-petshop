package br.com.wdc.petshop.domain.purchaseorder;

import java.time.LocalDateTime;
import java.util.List;

import br.com.wdc.framework.commons.serialization.KeyedEntity;
import br.com.wdc.petshop.domain.supplier.Supplier;
import br.com.wdc.petshop.domain.unit.Unit;

/** A purchase order to a supplier, for a unit. */
public class PurchaseOrder implements KeyedEntity {

    private Long id;

    public Long id() {
        return id;
    }

    public PurchaseOrder withId(Long id) {
        this.id = id;
        return this;
    }

    /** By key. */
    private Supplier supplier;

    public Supplier supplier() {
        return supplier;
    }

    public PurchaseOrder withSupplier(Supplier supplier) {
        this.supplier = supplier;
        return this;
    }

    /** By key. */
    private Unit unit;

    public Unit unit() {
        return unit;
    }

    public PurchaseOrder withUnit(Unit unit) {
        this.unit = unit;
        return this;
    }

    private PurchaseOrderStatus status;

    public PurchaseOrderStatus status() {
        return status;
    }

    public PurchaseOrder withStatus(PurchaseOrderStatus status) {
        this.status = status;
        return this;
    }

    /** In order (owned: written with the order). */
    private List<PurchaseOrderItem> items;

    public List<PurchaseOrderItem> items() {
        return items;
    }

    public PurchaseOrder withItems(List<PurchaseOrderItem> items) {
        this.items = items;
        return this;
    }

    /** The store's wall clock. */
    private LocalDateTime createdAt;

    public LocalDateTime createdAt() {
        return createdAt;
    }

    public PurchaseOrder withCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
        return this;
    }

    @Override
    public Long key() {
        return id;
    }
}
