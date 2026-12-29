package br.com.wdc.petshop.api.impl.cash;

import static br.com.wdc.framework.domain.projection.ProjectionValues.PV;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.EnumMap;
import java.util.List;
import java.util.Objects;

import br.com.wdc.petshop.api.cash.CashStructs;
import br.com.wdc.petshop.api.cash.CashStructs.CashSummary;
import br.com.wdc.petshop.api.cash.CashStructs.MethodTotal;
import br.com.wdc.petshop.api.cash.CashStructs.Movement;
import br.com.wdc.petshop.api.impl.Codes;
import br.com.wdc.petshop.api.sale.SaleStructs;
import br.com.wdc.petshop.domain.cashregister.CashMovement;
import br.com.wdc.petshop.domain.cashregister.CashMovementKind;
import br.com.wdc.petshop.domain.cashregister.CashRegister;
import br.com.wdc.petshop.domain.cashregister.ExpectedCash;
import br.com.wdc.petshop.domain.sale.PaymentMethod;
import br.com.wdc.petshop.domain.sale.Sale;
import br.com.wdc.petshop.domain.sale.SaleCriteria;
import br.com.wdc.petshop.domain.sale.SalePayment;
import br.com.wdc.petshop.domain.sale.SaleStatus;
import br.com.wdc.petshop.domain.unit.Unit;

/**
 * A register mapped: the record, its unit's name, its movements, and its paid sales' payments, read in one query, the
 * day's totals computed from them.
 */
final class AuxCashRows {

    static final DateTimeFormatter MINUTE = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

    /** The registers a query lists: a month of days and then some. */
    static final int MOST = 400;

    private AuxCashRows() {
    }

    static CashRegister projection() {
        return new CashRegister()
                .withId(PV.i64)
                .withUnit(new Unit()
                        .withId(PV.i64)
                        .withName(PV.str))
                .withDate(LocalDate.MIN)
                .withOpening(PV.i32)
                .withMovements(movementsProjection())
                .withClosing(PV.i32)
                .withDifference(PV.i32)
                .withSales(PV.singletonList(new Sale()
                        .withId(PV.i64)
                        .withStatus(SaleStatus.PAID)
                        .withPayments(PV.singletonList(new SalePayment()
                                .withMethod(PaymentMethod.CASH)
                                .withAmount(PV.i32), null)),
                        new SaleCriteria().withStatus(SaleStatus.PAID)));
    }

    static List<CashMovement> movementsProjection() {
        return PV.singletonList(new CashMovement()
                .withKind(CashMovementKind.WITHDRAWAL)
                .withAmount(PV.i32)
                .withAt(LocalDateTime.MIN)
                .withNote(PV.str), null);
    }

    /** The cash the register's paid sales brought in. */
    static int cashInOf(CashRegister register) {
        return register.sales() == null ? 0
                : register.sales()
                        .stream()
                        .flatMap(sale -> Objects.requireNonNullElse(sale.payments(), List.<SalePayment>of())
                                .stream())
                        .filter(payment -> payment.method() == PaymentMethod.CASH)
                        .mapToInt(SalePayment::amount)
                        .sum();
    }

    static CashSummary summaryOf(CashRegister register) {
        var byMethod = new EnumMap<PaymentMethod, Integer>(PaymentMethod.class);
        for (var method : PaymentMethod.values()) {
            byMethod.put(method, 0);
        }
        var sales = register.sales() == null ? List.<Sale>of() : register.sales();
        for (var sale : sales) {
            for (var payment : sale.payments() == null ? List.<SalePayment>of() : sale.payments()) {
                byMethod.merge(payment.method(), payment.amount(), Integer::sum);
            }
        }
        var cashIn = cashInOf(register);
        var movements = register.movements() == null ? List.<CashMovement>of() : register.movements();
        return new CashSummary(register.id(), register.unit()
                .id(),
                register.unit()
                        .name() == null ? ""
                                : register.unit()
                                        .name(),
                register.date()
                        .toString(),
                register.opening(), movements.stream()
                        .map(movement -> new Movement(Codes.as(CashStructs.CashMovementKind.class, movement
                                .kind()), movement.amount(),
                                movement.at() == null ? ""
                                        : MINUTE.format(movement.at()),
                                movement.note() == null ? "" : movement.note()))
                        .toList(),
                register.closing(), register.difference(), sales.size(), byMethod.entrySet()
                        .stream()
                        .map(entry -> new MethodTotal(Codes.as(SaleStructs.PaymentMethod.class, entry.getKey()),
                                entry.getValue()))
                        .toList(),
                cashIn, ExpectedCash.of(register, cashIn));
    }
}
