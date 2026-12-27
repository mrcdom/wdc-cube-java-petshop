package br.com.wdc.petshop.domain.cashregister;

import java.time.LocalDate;
import java.util.List;

import br.com.wdc.framework.commons.serialization.KeyedEntity;
import br.com.wdc.petshop.domain.sale.Sale;
import br.com.wdc.petshop.domain.unit.Unit;

/** A cash register: one per unit and day. */
public class CashRegister implements KeyedEntity {

    private Long id;

    public Long id() {
        return id;
    }

    public CashRegister withId(Long id) {
        this.id = id;
        return this;
    }

    /** By key. */
    private Unit unit;

    public Unit unit() {
        return unit;
    }

    public CashRegister withUnit(Unit unit) {
        this.unit = unit;
        return this;
    }

    private LocalDate date;

    public LocalDate date() {
        return date;
    }

    public CashRegister withDate(LocalDate date) {
        this.date = date;
        return this;
    }

    /** In cents. */
    private Integer opening;

    public Integer opening() {
        return opening;
    }

    public CashRegister withOpening(Integer opening) {
        this.opening = opening;
        return this;
    }

    /** In order (owned: written with the register). */
    private List<CashMovement> movements;

    public List<CashMovement> movements() {
        return movements;
    }

    public CashRegister withMovements(List<CashMovement> movements) {
        this.movements = movements;
        return this;
    }

    /** In cents; {@code null} while open. */
    private Integer closing;

    public Integer closing() {
        return closing;
    }

    public CashRegister withClosing(Integer closing) {
        this.closing = closing;
        return this;
    }

    /** In cents; {@code null} while open. */
    private Integer difference;

    public Integer difference() {
        return difference;
    }

    public CashRegister withDifference(Integer difference) {
        this.difference = difference;
        return this;
    }

    /** The sales paid at it. */
    private List<Sale> sales;

    public List<Sale> sales() {
        return sales;
    }

    public CashRegister withSales(List<Sale> sales) {
        this.sales = sales;
        return this;
    }

    @Override
    public Long key() {
        return id;
    }
}
