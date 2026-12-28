package br.com.wdc.petshop.api.impl.cash;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.EnumMap;
import java.util.List;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.cash.CashStructs;
import br.com.wdc.petshop.api.cash.CashStructs.CashSummary;
import br.com.wdc.petshop.api.cash.CashStructs.MethodTotal;
import br.com.wdc.petshop.api.cash.CashStructs.Movement;
import br.com.wdc.petshop.api.impl.UserUnits;
import br.com.wdc.petshop.domain.PetshopAmbient;
import br.com.wdc.petshop.domain.cashregister.CashMovement;
import br.com.wdc.petshop.domain.cashregister.CashMovementKind;
import br.com.wdc.petshop.domain.cashregister.CashRegister;
import br.com.wdc.petshop.domain.cashregister.CashRegisterCriteria;
import br.com.wdc.petshop.domain.cashregister.CashRegisterRepository;
import br.com.wdc.petshop.domain.cashregister.ExpectedCash;
import br.com.wdc.petshop.domain.sale.PaymentMethod;
import br.com.wdc.petshop.domain.sale.Sale;
import br.com.wdc.petshop.domain.sale.SaleCriteria;
import br.com.wdc.petshop.domain.sale.SalePayment;
import br.com.wdc.petshop.domain.sale.SaleStatus;
import br.com.wdc.petshop.domain.unit.Unit;

/**
 * A register as the actions of the subject {@code cash} answer it: the record, its unit's name, its movements, and its
 * paid sales' payments, read in one query, the day's totals computed from them.
 */
public final class CashRows {

    static final DateTimeFormatter MINUTE = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

    /** The registers a query lists: a month of days and then some. */
    static final int MOST = 400;

    private CashRows() {
    }

    static CashRegister projection() {
        var pv = ProjectionValues.INSTANCE;
        return new CashRegister().withId(pv.i64)
                .withUnit(new Unit().withId(pv.i64)
                        .withName(pv.str))
                .withDate(LocalDate.MIN)
                .withOpening(pv.i32)
                .withMovements(movementsProjection())
                .withClosing(pv.i32)
                .withDifference(pv.i32)
                .withSales(pv.singletonList(new Sale().withId(pv.i64)
                        .withStatus(SaleStatus.PAID)
                        .withPayments(pv.singletonList(new SalePayment().withMethod(PaymentMethod.CASH)
                                .withAmount(pv.i32), null)), new SaleCriteria().withStatus(SaleStatus.PAID)));
    }

    static List<CashMovement> movementsProjection() {
        var pv = ProjectionValues.INSTANCE;
        return pv.singletonList(new CashMovement().withKind(CashMovementKind.WITHDRAWAL)
                .withAmount(pv.i32)
                .withAt(LocalDateTime.MIN)
                .withNote(pv.str), null);
    }

    /** The cash the register's paid sales brought in. */
    static int cashInOf(CashRegister register) {
        return register.sales() == null ? 0
                : register.sales()
                        .stream()
                        .flatMap(sale -> sale.payments() == null ? java.util.stream.Stream.<SalePayment>empty()
                                : sale.payments()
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
                .id(), register.unit()
                        .name() == null ? ""
                                : register.unit()
                                        .name(),
                register.date()
                        .toString(),
                register.opening(), movements.stream()
                        .map(movement -> new Movement(movement.kind()
                                .name(), movement.amount(), movement.at() == null ? ""
                                        : MINUTE.format(movement.at()),
                                movement.note() == null ? "" : movement.note()))
                        .toList(),
                register.closing(), register.difference(), sales.size(), byMethod.entrySet()
                        .stream()
                        .map(entry -> new MethodTotal(entry.getKey()
                                .name(), entry.getValue()))
                        .toList(),
                cashIn, ExpectedCash.of(register, cashIn));
    }

    /** A register of the caller's units, by the row's projection; {@code REGISTER_NOT_FOUND} otherwise. */
    static CashRegister find(CashRegisterRepository registers, Long registerId, ApiContext context) {
        var register = registerId == null ? null : registers.fetchById(registerId, projection());
        if (register == null || !UserUnits.of(context)
                .contains(register.unit()
                        .id())) {
            throw new ApiException(CashStructs.Error.REGISTER_NOT_FOUND);
        }
        return register;
    }

    /** The unit's register of {@code day} while open: its key; {@code null} for none. */
    public static Long openRegisterOf(long unitId, LocalDate day, PetshopAmbient ambient) {
        var found = CashRegisterRepository.BEAN.get()
                .with(ambient)
                .fetch(new CashRegisterCriteria().withUnitId(unitId)
                        .withDate(day)
                        .withOpen(true)
                        .withProjection(new CashRegister().withId(ProjectionValues.INSTANCE.i64)), 0, 1);
        return found.isEmpty() ? null : found.get(0)
                .id();
    }
}
