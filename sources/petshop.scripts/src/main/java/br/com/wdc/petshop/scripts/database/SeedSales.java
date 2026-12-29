package br.com.wdc.petshop.scripts.database;

import static br.com.wdc.petshop.persistence.scheme.Tables.EN_CASH_MOVEMENT;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_CASH_REGISTER;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_CUSTOMER;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_SALE;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_SALE_ITEM;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_SALE_PAYMENT;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.jooq.DSLContext;
import org.jooq.impl.DSL;

import br.com.wdc.petshop.domain.security.Profile;
import br.com.wdc.petshop.scripts.database.SeedData.Text;

/**
 * The sales (about 20 thousand, 60 thousand items) and the cash registers (one per unit per open day), over the six
 * months up to the anchor; the on-account sales of the last 60 days become the customers' debt. The TypeScript seed's
 * {@code sales.ts}, draw by draw in the same order.
 */
final class SeedSales {

    record Item(String kind, long refId, int quantity, int price, int discount) {
    }

    record Payment(String method, int amount, int installments) {
    }

    record Sale(long id, long unitId, long cashId, long sellerId, Long customerId, String status, List<Item> items,
            List<Payment> payments, int total, LocalDateTime at) {
    }

    record Movement(String kind, int amount, LocalDateTime at, Text note) {
    }

    record CashRegister(long id, long unitId, LocalDate date, int opening, List<Movement> movements, Integer closing,
            Integer difference) {
    }

    /** The sales, the registers, and every customer's balance after them (by id). */
    record Sales(List<Sale> sales, List<CashRegister> cash, Map<Long, Integer> balances) {
    }

    /** A register's opening amount: R$ 200.00. */
    static final int CASH_OPENING = 20_000;

    private static final Text CHANGE_FUND = new Text("Change fund", "Troco", "Fondo cassa");

    private static final Text SAFE_DEPOSIT = new Text("Deposit to safe", "Depósito no cofre",
            "Versamento in cassaforte");

    private static final Map<Long, Double> UNIT_FACTOR = Map.of(1L, 1.35, 2L, 0.8, 3L, 0.95, 4L, 0.9);

    private static final double SALES_PER_DAY = 35.5;

    private static final List<Map.Entry<Integer, Integer>> LINES = List.of(Map.entry(1, 18), Map.entry(2, 24),
            Map.entry(3, 22), Map.entry(4, 16), Map.entry(5, 11), Map.entry(6, 9));

    private static final List<Map.Entry<Integer, Integer>> QUANTITIES = List.of(Map.entry(1, 70), Map.entry(2, 20),
            Map.entry(3, 7), Map.entry(4, 3));

    private static final List<String> SIZES = List.of("S", "M", "M", "L", "XL");

    /** A draw over the weights (index 0 has none): a cumulative sum searched by halves, as the TypeScript seed's. */
    private static final class Sampler {

        private final SeedRng rng;

        private final double[] cumulative;

        private final double total;

        Sampler(SeedRng rng, double[] weights) {
            this.rng = rng;
            this.cumulative = new double[weights.length];
            var total = 0.0;
            for (var i = 0; i < weights.length; i++) {
                total += weights[i];
                this.cumulative[i] = total;
            }
            this.total = total;
        }

        int next() {
            var target = this.rng.next() * this.total;
            var lo = 0;
            var hi = this.cumulative.length - 1;
            while (lo < hi) {
                var mid = (lo + hi) >> 1;
                if (this.cumulative[mid] < target) {
                    lo = mid + 1;
                } else {
                    hi = mid;
                }
            }
            return lo;
        }
    }

    private static int sizeIndex(String size) {
        return switch (size) {
        case "S" -> 0;
        case "M" -> 1;
        case "L" -> 2;
        default -> 3;
        };
    }

    static Sales generate(SeedContext ctx, List<SeedSchedule.Unit> units, List<SeedSchedule.Staff> users,
            List<SeedPeople.Customer> customers, List<SeedCatalog.Product> products,
            List<SeedSchedule.Service> services, double[] popularity) {
        var rng = ctx.rng("vendas");
        var pickProduct = new Sampler(rng, popularity);
        var sellable = services.stream()
                .filter(s -> !"boarding".equals(s.category()) && s.prices()[1] > 0)
                .toList();
        var customersByUnit = new LinkedHashMap<Long, List<SeedPeople.Customer>>();
        for (var customer : customers) {
            customersByUnit.computeIfAbsent(customer.unitId(), _ -> new ArrayList<>())
                    .add(customer);
        }
        var nowMinutes = ctx.now()
                .getHour() * 60 + ctx.now()
                        .getMinute();
        var anchorDay = ctx.anchor()
                .toEpochDay();
        var sales = new ArrayList<Sale>();
        var cash = new ArrayList<CashRegister>();

        for (var day = ctx.first()
                .toEpochDay(); day <= anchorDay; day++) {
            var date = LocalDate.ofEpochDay(day);
            var today = day == anchorDay;
            var daySales = new ArrayList<Sale>();
            for (var unit : units) {
                var hours = SeedSchedule.openHours(unit, date);
                if (hours == null) {
                    continue;
                }
                var open = hours.opens();
                var closeTime = hours.closes();
                var close = today ? Math.min(closeTime, nowMinutes) : closeTime;
                var register = new CashRegister(cash.size() + 1L, unit.id(), date, CASH_OPENING, null, null, null);
                cash.add(register);
                var span = (closeTime - open) / 600.0;
                var expected = SALES_PER_DAY * UNIT_FACTOR.get(unit.id()) * span * (close - open) / Math.max(1,
                        closeTime - open);
                var count = (int) Math.max(0, Math.round(expected * (0.75 + rng.next() * 0.5)));
                var team = users.stream()
                        .filter(u -> (u.profile() == Profile.CASHIER || u.profile() == Profile.RECEPTIONIST || u
                                .profile() == Profile.MANAGER) && u.unitIds()
                                        .contains(unit.id()))
                        .toList();
                var pool = customersByUnit.get(unit.id());
                for (var i = 0; i < count; i++) {
                    var minute = rng.integer(open, Math.max(open, close - 1));
                    var items = new ArrayList<Item>();
                    var lines = rng.weighted(LINES);
                    var discount = rng.chance(0.1) ? rng.pick(List.of(0.05, 0.1)) : 0.0;
                    for (var j = 0; j < lines; j++) {
                        if (rng.chance(0.2)) {
                            var service = rng.pick(sellable);
                            var size = rng.pick(SIZES);
                            var price = service.prices()[sizeIndex(size)];
                            items.add(new Item("service", service.id(), 1, price, (int) Math.round(price * discount)));
                        } else {
                            var product = products.get(Math.max(1, pickProduct.next()) - 1);
                            if (items.stream()
                                    .anyMatch(item -> "product".equals(item.kind()) && item.refId() == product.id())) {
                                continue;
                            }
                            var quantity = rng.weighted(QUANTITIES);
                            items.add(new Item("product", product.id(), quantity, product.price(), (int) Math.round(
                                    product.price() * quantity * discount)));
                        }
                    }
                    if (items.isEmpty()) {
                        continue;
                    }
                    var total = items.stream()
                            .mapToInt(item -> item.price() * item.quantity() - item.discount())
                            .sum();
                    var customer = rng.chance(0.7) ? rng.pick(pool) : null;
                    var method = rng.weighted(List.of(Map.entry("cash", 18), Map.entry("pix", 32), Map.entry("debit",
                            20), Map.entry("credit", 25), Map.entry("on_account", customer != null ? 5 : 0)));
                    var payments = new ArrayList<Payment>();
                    if (!"on_account".equals(method) && !"cash".equals(method) && total > 6000 && rng.chance(0.08)) {
                        var part = (int) Math.round(total * (double) rng.integer(20, 60) / 100);
                        payments.add(new Payment("cash", part, 1));
                        payments.add(new Payment(method, total - part, 1));
                    } else {
                        var installments = "credit".equals(method) && total > 20000 ? rng.integer(1, Math.min(6, total
                                / 10000)) : 1;
                        payments.add(new Payment(method, total, installments));
                    }
                    var sellerId = rng.pick(team)
                            .id();
                    var status = rng.chance(0.02) ? "cancelled" : "paid";
                    daySales.add(new Sale(0, unit.id(), register.id(), sellerId, customer == null ? null : customer
                            .id(), status, List.copyOf(items), List.copyOf(payments), total, date.atTime(minute / 60,
                                    minute % 60)));
                }
            }
            daySales.sort(Comparator.comparing(Sale::at)
                    .thenComparingLong(Sale::unitId));
            for (var sale : daySales) {
                sales.add(new Sale(sales.size() + 1L, sale.unitId(), sale.cashId(), sale.sellerId(), sale.customerId(),
                        sale.status(), sale.items(), sale.payments(), sale.total(), sale.at()));
            }
        }

        // the registers: withdrawals when the drawer fills up; the closing, now and then with a difference
        var cashByRegister = new HashMap<Long, Integer>();
        for (var sale : sales) {
            cashByRegister.merge(sale.cashId(), cashOf(sale), Integer::sum);
        }
        var unitsById = new HashMap<Long, SeedSchedule.Unit>();
        units.forEach(unit -> unitsById.put(unit.id(), unit));
        var closed = new ArrayList<CashRegister>(cash.size());
        for (var register : cash) {
            var today = register.date()
                    .equals(ctx.anchor());
            var cashIn = cashByRegister.getOrDefault(register.id(), 0);
            var hours = SeedSchedule.openHours(unitsById.get(register.unitId()), register.date());
            var movements = new ArrayList<Movement>();
            if (rng.chance(0.05)) {
                movements.add(new Movement("top_up", 5000, at(register.date(), hours.opens() + 30), CHANGE_FUND));
            }
            var drawer = register.opening() + cashIn;
            for (var k = 0; drawer > 60_000 && k < 2; k++) {
                var amount = (int) (Math.round(drawer * 0.6 / 1000) * 1000);
                var minute = Math.min(hours.opens() + 240 + k * 120, today ? nowMinutes - 5 : hours.closes() - 10);
                movements.add(new Movement("withdrawal", amount, at(register.date(), minute), SAFE_DEPOSIT));
                drawer -= amount;
            }
            if (today) {
                closed.add(new CashRegister(register.id(), register.unitId(), register.date(), register.opening(), List
                        .copyOf(movements), null, null));
                continue;
            }
            var expected = register.opening() + cashIn;
            for (var movement : movements) {
                expected += "top_up".equals(movement.kind()) ? movement.amount() : -movement.amount();
            }
            var difference = rng.chance(0.8) ? 0 : rng.integer(-3000, 1500);
            closed.add(new CashRegister(register.id(), register.unitId(), register.date(), register.opening(), List
                    .copyOf(movements), expected + difference, difference));
        }

        // the on-account sales of the last 60 days become a debt; some customers have credit
        var balances = new LinkedHashMap<Long, Integer>();
        customers.forEach(customer -> balances.put(customer.id(), customer.balance()));
        for (var sale : sales) {
            if (!"paid".equals(sale.status()) || sale.customerId() == null || anchorDay - sale.at()
                    .toLocalDate()
                    .toEpochDay() > 60) {
                continue;
            }
            var onAccount = sale.payments()
                    .stream()
                    .filter(p -> "on_account".equals(p.method()))
                    .mapToInt(Payment::amount)
                    .sum();
            if (onAccount != 0) {
                balances.merge(sale.customerId(), -onAccount, Integer::sum);
            }
        }
        for (var customer : customers) {
            if (balances.get(customer.id()) == 0 && rng.chance(0.02)) {
                balances.put(customer.id(), rng.integer(1, 10) * 1000);
            }
        }
        return new Sales(List.copyOf(sales), List.copyOf(closed), balances);
    }

    // :: Loading

    /**
     * Loads the registers with their movements, then the sales with their items and payments, and writes the balances
     * the sales changed (the customers were loaded with the ones before them); answers the counts of the sales and the
     * registers.
     */
    static int[] load(DSLContext dsl, Sales generated, List<SeedPeople.Customer> before) {
        var c = EN_CASH_REGISTER;
        SeedLoad.rows(dsl, c, List.of(c.ID, c.UNIT_ID, c.DAY, c.OPENING, c.CLOSING, c.DIFFERENCE), generated.cash(),
                row -> Arrays.asList(row.id(), row.unitId(), row.date(), row.opening(), row.closing(), row
                        .difference()));
        var movements = new ArrayList<Object[]>();
        for (var register : generated.cash()) {
            for (var i = 0; i < register.movements()
                    .size(); i++) {
                var m = register.movements()
                        .get(i);
                movements.add(new Object[] { register.id(), i + 1, m.kind()
                        .toUpperCase(Locale.ROOT), m.amount(), m.at(), m.note()
                                .en(),
                        m.note()
                                .pt(),
                        m.note()
                                .it() });
            }
        }
        var cm = EN_CASH_MOVEMENT;
        SeedLoad.rows(dsl, cm, List.of(cm.CASH_REGISTER_ID, cm.POSITION, cm.KIND, cm.AMOUNT, cm.HAPPENED_AT, cm.NOTE,
                cm.NOTE_PT, cm.NOTE_IT), movements, Arrays::asList);

        var s = EN_SALE;
        SeedLoad.rows(dsl, s, List.of(s.ID, s.UNIT_ID, s.CASH_ID, s.SELLER_ID, s.CUSTOMER_ID, s.STATUS, s.TOTAL,
                s.HAPPENED_AT), generated.sales(), row -> Arrays.asList(row.id(), row.unitId(), row.cashId(), row
                        .sellerId(), row.customerId(), row.status()
                                .toUpperCase(Locale.ROOT),
                        row.total(), row.at()));
        var items = new ArrayList<Object[]>();
        var payments = new ArrayList<Object[]>();
        for (var sale : generated.sales()) {
            for (var i = 0; i < sale.items()
                    .size(); i++) {
                var item = sale.items()
                        .get(i);
                items.add(new Object[] { sale.id(), i + 1, item.kind()
                        .toUpperCase(Locale.ROOT), item.refId(), item.quantity(), item.price(), item.discount() });
            }
            for (var i = 0; i < sale.payments()
                    .size(); i++) {
                var payment = sale.payments()
                        .get(i);
                payments.add(new Object[] { sale.id(), i + 1, payment.method()
                        .toUpperCase(Locale.ROOT), payment.amount(), payment.installments() });
            }
        }
        var si = EN_SALE_ITEM;
        SeedLoad.rows(dsl, si, List.of(si.SALE_ID, si.POSITION, si.KIND, si.REF_ID, si.QUANTITY, si.PRICE,
                si.DISCOUNT), items, Arrays::asList);
        var sp = EN_SALE_PAYMENT;
        SeedLoad.rows(dsl, sp, List.of(sp.SALE_ID, sp.POSITION, sp.METHOD, sp.AMOUNT, sp.INSTALLMENTS), payments,
                Arrays::asList);

        // the balances the sales changed
        var changed = new ArrayList<Object[]>();
        for (var customer : before) {
            var balance = generated.balances()
                    .get(customer.id());
            if (balance != customer.balance()) {
                changed.add(new Object[] { customer.id(), balance });
            }
        }
        for (var from = 0; from < changed.size(); from += SeedLoad.CHUNK) {
            var chunk = changed.subList(from, Math.min(changed.size(), from + SeedLoad.CHUNK));
            // no array of a generic type is made without an unchecked conversion: the rows are all Row2<Long, Integer>
            @SuppressWarnings("unchecked")
            org.jooq.Row2<Long, Integer>[] rows = chunk.stream()
                    .map(row -> DSL.row((Long) row[0], (Integer) row[1]))
                    .toArray(org.jooq.Row2[]::new);
            var values = DSL.values(rows)
                    .as("b", "id", "balance");
            dsl.update(EN_CUSTOMER)
                    .set(EN_CUSTOMER.BALANCE, values.field("balance", Integer.class))
                    .from(values)
                    .where(EN_CUSTOMER.ID.eq(values.field("id", Long.class)))
                    .execute();
        }

        SeedLoad.sequenceAfter(dsl, "sq_cash_register", "en_cash_register");
        SeedLoad.sequenceAfter(dsl, "sq_sale", "en_sale");
        return new int[] { generated.sales()
                .size(),
                generated.cash()
                        .size() };
    }

    /** The cash a sale put into the drawer: its cash payments, when paid. */
    static int cashOf(Sale sale) {
        return "paid".equals(sale.status()) ? sale.payments()
                .stream()
                .filter(p -> "cash".equals(p.method()))
                .mapToInt(Payment::amount)
                .sum() : 0;
    }

    private static LocalDateTime at(LocalDate date, int minutes) {
        return date.atTime(minutes / 60, minutes % 60);
    }
}
