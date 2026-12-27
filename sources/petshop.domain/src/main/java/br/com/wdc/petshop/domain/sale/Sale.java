package br.com.wdc.petshop.domain.sale;

import java.time.LocalDateTime;
import java.util.List;

import br.com.wdc.framework.commons.serialization.KeyedEntity;
import br.com.wdc.petshop.domain.cashregister.CashRegister;
import br.com.wdc.petshop.domain.customer.Customer;
import br.com.wdc.petshop.domain.unit.Unit;
import br.com.wdc.petshop.domain.user.User;

/** A sale of the point of sale. */
public class Sale implements KeyedEntity {

    private Long id;

    public Long id() {
        return id;
    }

    public Sale withId(Long id) {
        this.id = id;
        return this;
    }

    /** By key. */
    private Unit unit;

    public Unit unit() {
        return unit;
    }

    public Sale withUnit(Unit unit) {
        this.unit = unit;
        return this;
    }

    /** The register it was paid at, by key. */
    private CashRegister cashRegister;

    public CashRegister cashRegister() {
        return cashRegister;
    }

    public Sale withCashRegister(CashRegister cashRegister) {
        this.cashRegister = cashRegister;
        return this;
    }

    /** By key; no foreign key: the user may be deleted. */
    private User seller;

    public User seller() {
        return seller;
    }

    public Sale withSeller(User seller) {
        this.seller = seller;
        return this;
    }

    /** By key; {@code null} for an anonymous sale. */
    private Customer customer;

    public Customer customer() {
        return customer;
    }

    public Sale withCustomer(Customer customer) {
        this.customer = customer;
        return this;
    }

    private SaleStatus status;

    public SaleStatus status() {
        return status;
    }

    public Sale withStatus(SaleStatus status) {
        this.status = status;
        return this;
    }

    /** In order (owned: written with the sale). */
    private List<SaleItem> items;

    public List<SaleItem> items() {
        return items;
    }

    public Sale withItems(List<SaleItem> items) {
        this.items = items;
        return this;
    }

    /** In order (owned: written with the sale). */
    private List<SalePayment> payments;

    public List<SalePayment> payments() {
        return payments;
    }

    public Sale withPayments(List<SalePayment> payments) {
        this.payments = payments;
        return this;
    }

    /** In cents. */
    private Integer total;

    public Integer total() {
        return total;
    }

    public Sale withTotal(Integer total) {
        this.total = total;
        return this;
    }

    /** The store's wall clock. */
    private LocalDateTime at;

    public LocalDateTime at() {
        return at;
    }

    public Sale withAt(LocalDateTime at) {
        this.at = at;
        return this;
    }

    /** Derived, read-only: the sum of the items' quantities. */
    private Integer itemCount;

    public Integer itemCount() {
        return itemCount;
    }

    public Sale withItemCount(Integer itemCount) {
        this.itemCount = itemCount;
        return this;
    }

    @Override
    public Long key() {
        return id;
    }
}
