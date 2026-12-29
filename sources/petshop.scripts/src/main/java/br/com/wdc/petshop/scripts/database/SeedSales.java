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
            var sum = 0.0;
            for (var i = 0; i < weights.length; i++) {
                sum += weights[i];
                this.cumulative[i] = sum;
            }
            this.total = sum;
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

    static Sales generate(SeedContext ctx, List<SeedSchedule.Unit> units, List<SeedSchedule.Staff> users,
            List<SeedPeople.Customer> customers, List<SeedCatalog.Product> products,
            List<SeedSchedule.Service> services, double[] popularity) {
        var gen = new Generation(ctx, units, users, customers, products, services, popularity);
        for (var day = ctx.first()
                .toEpochDay(); day <= gen.anchorDay; day++) {
            gen.day(day);
        }
        var closed = gen.closeRegisters();
        return new Sales(List.copyOf(gen.sales), List.copyOf(closed), gen.balances());
    }

    /** One run of the generation: what every step draws from, and the sales and registers made so far. */
    private static final class Generation {

        final SeedContext ctx;

        final SeedRng rng;

        final List<SeedSchedule.Unit> units;

        final List<SeedSchedule.Staff> users;

        final List<SeedPeople.Customer> customers;

        final List<SeedCatalog.Product> products;

        final Sampler pickProduct;

        final List<SeedSchedule.Service> sellable;

        final Map<Long, List<SeedPeople.Customer>> customersByUnit = new LinkedHashMap<>();

        final int nowMinutes;

        final long anchorDay;

        final List<Sale> sales = new ArrayList<>();

        final List<CashRegister> cash = new ArrayList<>();

        Generation(SeedContext ctx, List<SeedSchedule.Unit> units, List<SeedSchedule.Staff> users,
                List<SeedPeople.Customer> customers, List<SeedCatalog.Product> products,
                List<SeedSchedule.Service> services, double[] popularity) {
            this.ctx = ctx;
            this.rng = ctx.rng("vendas");
            this.units = units;
            this.users = users;
            this.customers = customers;
            this.products = products;
            this.pickProduct = new Sampler(this.rng, popularity);
            this.sellable = services.stream()
                    .filter(s -> !"boarding".equals(s.category()) && s.prices()[1] > 0)
                    .toList();
            for (var customer : customers) {
                this.customersByUnit.computeIfAbsent(customer.unitId(), _ -> new ArrayList<>())
                        .add(customer);
            }
            this.nowMinutes = ctx.now()
                    .getHour() * 60 + ctx.now()
                            .getMinute();
            this.anchorDay = ctx.anchor()
                    .toEpochDay();
        }

        /** A day's sales in every unit open that day, numbered in the order they happened. */
        void day(long day) {
            var date = LocalDate.ofEpochDay(day);
            var today = day == this.anchorDay;
            var daySales = new ArrayList<Sale>();
            for (var unit : this.units) {
                unitDay(unit, date, today, daySales);
            }
            daySales.sort(Comparator.comparing(Sale::at)
                    .thenComparingLong(Sale::unitId));
            for (var sale : daySales) {
                this.sales.add(new Sale(this.sales.size() + 1L, sale.unitId(), sale.cashId(), sale.sellerId(), sale
                        .customerId(), sale.status(), sale.items(), sale.payments(), sale.total(), sale.at()));
            }
        }

        /** A unit's register of the day and its sales, up to now on the anchor day; nothing when it is closed. */
        private void unitDay(SeedSchedule.Unit unit, LocalDate date, boolean today, List<Sale> daySales) {
            var hours = SeedSchedule.openHours(unit, date);
            if (hours == null) {
                return;
            }
            var open = hours.opens();
            var closeTime = hours.closes();
            var close = today ? Math.min(closeTime, this.nowMinutes) : closeTime;
            var register = new CashRegister(this.cash.size() + 1L, unit.id(), date, CASH_OPENING, null, null, null);
            this.cash.add(register);
            var span = (closeTime - open) / 600.0;
            var expected = SALES_PER_DAY * UNIT_FACTOR.get(unit.id()) * span * (close - open) / Math.max(1, closeTime
                    - open);
            var count = (int) Math.max(0, Math.round(expected * (0.75 + this.rng.next() * 0.5)));
            var team = this.users.stream()
                    .filter(u -> sells(u) && u.unitIds()
                            .contains(unit.id()))
                    .toList();
            var pool = this.customersByUnit.get(unit.id());
            for (var i = 0; i < count; i++) {
                var minute = this.rng.integer(open, Math.max(open, close - 1));
                var sale = sale(unit, register, date.atTime(minute / 60, minute % 60), team, pool);
                if (sale != null) {
                    daySales.add(sale);
                }
            }
        }

        /** A sale at {@code at}; {@code null} when its lines drew nothing. */
        private Sale sale(SeedSchedule.Unit unit, CashRegister register, LocalDateTime at,
                List<SeedSchedule.Staff> team, List<SeedPeople.Customer> pool) {
            var items = items();
            if (items.isEmpty()) {
                return null;
            }
            var total = items.stream()
                    .mapToInt(item -> item.price() * item.quantity() - item.discount())
                    .sum();
            var customer = this.rng.chance(0.7) ? this.rng.pick(pool) : null;
            var method = this.rng.weighted(List.of(Map.entry("cash", 18), Map.entry("pix", 32), Map.entry("debit", 20),
                    Map.entry("credit", 25), Map.entry("on_account", customer != null ? 5 : 0)));
            var payments = payments(method, total);
            var sellerId = this.rng.pick(team)
                    .id();
            var status = this.rng.chance(0.02) ? "cancelled" : "paid";
            return new Sale(0, unit.id(), register.id(), sellerId, customer == null ? null : customer.id(), status, List
                    .copyOf(items), payments, total, at);
        }

        /** A sale's lines: a service now and then, else a product not on the sale yet; a discount over them all. */
        private List<Item> items() {
            var items = new ArrayList<Item>();
            var lines = this.rng.weighted(LINES);
            var discount = this.rng.chance(0.1) ? this.rng.pick(List.of(0.05, 0.1)) : 0.0;
            for (var j = 0; j < lines; j++) {
                if (this.rng.chance(0.2)) {
                    var service = this.rng.pick(this.sellable);
                    var size = this.rng.pick(SIZES);
                    var price = service.prices()[sizeIndex(size)];
                    items.add(new Item("service", service.id(), 1, price, (int) Math.round(price * discount)));
                } else {
                    var product = this.products.get(Math.max(1, this.pickProduct.next()) - 1);
                    if (items.stream()
                            .noneMatch(item -> "product".equals(item.kind()) && item.refId() == product.id())) {
                        var quantity = this.rng.weighted(QUANTITIES);
                        items.add(new Item("product", product.id(), quantity, product.price(), (int) Math.round(
                                product.price() * quantity * discount)));
                    }
                }
            }
            return items;
        }

        /** How a sale is paid: by {@code method}, now and then part in cash, a large credit one in installments. */
        private List<Payment> payments(String method, int total) {
            if (!"on_account".equals(method) && !"cash".equals(method) && total > 6000 && this.rng.chance(0.08)) {
                var part = (int) Math.round(total * (double) this.rng.integer(20, 60) / 100);
                return List.of(new Payment("cash", part, 1), new Payment(method, total - part, 1));
            }
            var installments = "credit".equals(method) && total > 20000 ? this.rng.integer(1, Math.min(6, total
                    / 10000)) : 1;
            return List.of(new Payment(method, total, installments));
        }

        /** The registers: withdrawals when the drawer fills up; the closing, now and then with a difference. */
        List<CashRegister> closeRegisters() {
            var cashByRegister = new HashMap<Long, Integer>();
            for (var sale : this.sales) {
                cashByRegister.merge(sale.cashId(), cashOf(sale), Integer::sum);
            }
            var unitsById = new HashMap<Long, SeedSchedule.Unit>();
            this.units.forEach(unit -> unitsById.put(unit.id(), unit));
            var closed = new ArrayList<CashRegister>(this.cash.size());
            for (var register : this.cash) {
                closed.add(closeRegister(register, cashByRegister.getOrDefault(register.id(), 0), unitsById.get(register
                        .unitId())));
            }
            return closed;
        }

        /** A register with its movements; closed, unless it is the anchor day's. */
        private CashRegister closeRegister(CashRegister register, int cashIn, SeedSchedule.Unit unit) {
            var today = register.date()
                    .equals(this.ctx.anchor());
            var hours = SeedSchedule.openHours(unit, register.date());
            var movements = new ArrayList<Movement>();
            if (this.rng.chance(0.05)) {
                movements.add(new Movement("top_up", 5000, at(register.date(), hours.opens() + 30), CHANGE_FUND));
            }
            var drawer = register.opening() + cashIn;
            for (var k = 0; drawer > 60_000 && k < 2; k++) {
                var amount = (int) (Math.round(drawer * 0.6 / 1000) * 1000);
                var minute = Math.min(hours.opens() + 240 + k * 120, today ? this.nowMinutes - 5 : hours.closes() - 10);
                movements.add(new Movement("withdrawal", amount, at(register.date(), minute), SAFE_DEPOSIT));
                drawer -= amount;
            }
            if (today) {
                return new CashRegister(register.id(), register.unitId(), register.date(), register.opening(), List
                        .copyOf(movements), null, null);
            }
            var expected = register.opening() + cashIn;
            for (var movement : movements) {
                expected += "top_up".equals(movement.kind()) ? movement.amount() : -movement.amount();
            }
            var difference = this.rng.chance(0.8) ? 0 : this.rng.integer(-3000, 1500);
            return new CashRegister(register.id(), register.unitId(), register.date(), register.opening(), List.copyOf(
                    movements), expected + difference, difference);
        }

        /** The on-account sales of the last 60 days become a debt; some customers have credit. */
        Map<Long, Integer> balances() {
            var balances = new LinkedHashMap<Long, Integer>();
            this.customers.forEach(customer -> balances.put(customer.id(), customer.balance()));
            for (var sale : this.sales) {
                if (owes(sale)) {
                    var onAccount = sale.payments()
                            .stream()
                            .filter(p -> "on_account".equals(p.method()))
                            .mapToInt(Payment::amount)
                            .sum();
                    if (onAccount != 0) {
                        balances.merge(sale.customerId(), -onAccount, Integer::sum);
                    }
                }
            }
            for (var customer : this.customers) {
                if (balances.get(customer.id()) == 0 && this.rng.chance(0.02)) {
                    balances.put(customer.id(), this.rng.integer(1, 10) * 1000);
                }
            }
            return balances;
        }

        /** Whether a sale counts in its customer's balance: paid, by a customer, in the last 60 days. */
        private boolean owes(Sale sale) {
            return "paid".equals(sale.status()) && sale.customerId() != null && this.anchorDay - sale.at()
                    .toLocalDate()
                    .toEpochDay() <= 60;
        }

        /** Whether a user sells at the counter: a cashier, the front desk or a manager. */
        private static boolean sells(SeedSchedule.Staff user) {
            return user.profile() == Profile.CASHIER || user.profile() == Profile.RECEPTIONIST || user
                    .profile() == Profile.MANAGER;
        }

        private static int sizeIndex(String size) {
            return switch (size) {
            case "S" -> 0;
            case "M" -> 1;
            case "L" -> 2;
            default -> 3;
            };
        }

        private static LocalDateTime at(LocalDate date, int minutes) {
            return date.atTime(minutes / 60, minutes % 60);
        }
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
                        .toUpperCase(Locale.ROOT), m.amount(), m.at(),
                        m.note()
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
                s.HAPPENED_AT), generated.sales(),
                row -> Arrays.asList(row.id(), row.unitId(), row.cashId(), row
                        .sellerId(), row.customerId(),
                        row.status()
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
}
