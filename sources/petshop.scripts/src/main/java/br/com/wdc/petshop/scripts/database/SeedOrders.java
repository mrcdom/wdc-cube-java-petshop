package br.com.wdc.petshop.scripts.database;

import static br.com.wdc.petshop.persistence.scheme.Tables.EN_PURCHASE_ORDER;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_PURCHASE_ORDER_ITEM;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_STOCK_MOVEMENT;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;

import org.jooq.DSLContext;

import br.com.wdc.petshop.domain.security.Profile;

/**
 * The purchase orders to the suppliers, and the stock movements: the receipts of the orders received, and sparse
 * inventory adjustments. The TypeScript seed's {@code catalog/orders.ts}, draw by draw in the same order.
 */
final class SeedOrders {

    record Item(long productId, int quantity, int cost) {
    }

    record Order(long id, long supplierId, long unitId, String status, List<Item> items, LocalDateTime createdAt) {
    }

    record Movement(long id, long productId, long unitId, String kind, int quantity, LocalDateTime at, long userId) {
    }

    record Orders(List<Order> orders, List<Movement> movements) {
    }

    private static final List<Long> UNITS = List.of(1L, 2L, 3L, 4L);

    private static final int ADJUSTMENTS = 300;

    static Orders generate(SeedContext ctx, List<SeedSchedule.Staff> users, SeedCatalog.Catalog catalog) {
        var rng = ctx.rng("pedidos");
        var bySupplier = new LinkedHashMap<Long, List<SeedCatalog.Product>>();
        for (var product : catalog.products()) {
            if (product.active()) {
                bySupplier.computeIfAbsent(product.supplierId(), _ -> new ArrayList<>())
                        .add(product);
            }
        }
        var drafts = new ArrayList<Order>();
        for (var supplier : catalog.suppliers()) {
            var products = bySupplier.getOrDefault(supplier.id(), List.of());
            if (products.isEmpty()) {
                continue;
            }
            var count = rng.integer(2, 5);
            for (var i = 0; i < count; i++) {
                drafts.add(draftOf(ctx, rng, supplier, products));
            }
        }
        drafts.sort(Comparator.comparing(Order::createdAt));
        var orders = new ArrayList<Order>();
        var movements = new ArrayList<Movement>();
        for (var draft : drafts) {
            var order = new Order(orders.size() + 1L, draft.supplierId(), draft.unitId(), draft.status(), draft
                    .items(), draft.createdAt());
            orders.add(order);
            receive(order, ctx, rng, users, catalog, movements);
        }
        // sparse inventory adjustments
        for (var i = 0; i < ADJUSTMENTS; i++) {
            var product = rng.pick(catalog.products());
            var unitId = rng.pick(UNITS);
            var quantity = rng.pick(List.of(-3, -2, -1, -1, 1, 2));
            var day = ctx.anchor()
                    .minusDays(rng.integer(0, 180));
            var when = at(day, rng.integer(8 * 60, 18 * 60));
            movements.add(new Movement(0, product.id(), unitId, "adjustment", quantity, when, managerOf(users,
                    unitId)));
        }
        movements.sort(Comparator.comparing(Movement::at));
        var numbered = new ArrayList<Movement>(movements.size());
        for (var movement : movements) {
            numbered.add(new Movement(numbered.size() + 1L, movement.productId(), movement.unitId(), movement.kind(),
                    movement.quantity(), movement.at(), movement.userId()));
        }
        return new Orders(List.copyOf(orders), List.copyOf(numbered));
    }

    /** An order to a supplier, up to six months back: a draft, sent, or received after the supplier's lead time. */
    private static Order draftOf(SeedContext ctx, SeedRng rng, SeedCatalog.Supplier supplier,
            List<SeedCatalog.Product> products) {
        var back = rng.integer(0, 180);
        // the chance is drawn only for an order of today or yesterday
        String status;
        if (back <= 1 && rng.chance(0.5)) {
            status = "draft";
        } else {
            status = back < supplier.leadDays() ? "sent" : "received";
        }
        var unitId = rng.pick(UNITS);
        var chosen = rng.sample(products, rng.integer(3, 10));
        var items = new ArrayList<Item>();
        for (var product : chosen) {
            items.add(new Item(product.id(), rng.pick(List.of(6, 12, 12, 24, 24, 36, 48)), product.cost()));
        }
        var createdAt = at(ctx.anchor()
                .minusDays(back), rng.integer(8 * 60, 17 * 60));
        return new Order(0, supplier.id(), unitId, status, List.copyOf(items), createdAt);
    }

    /** The unit's first manager; the first user when it has none. */
    private static long managerOf(List<SeedSchedule.Staff> users, long unitId) {
        return users.stream()
                .filter(user -> user.profile() == Profile.MANAGER && user.unitIds()
                        .contains(unitId))
                .findFirst()
                .orElse(users.get(0))
                .id();
    }

    private static LocalDateTime at(java.time.LocalDate day, int minutes) {
        return day.atTime(minutes / 60, minutes % 60);
    }

    // :: Loading

    /** Loads the orders with their items and the movements; answers their counts. */
    static int[] load(DSLContext dsl, Orders generated) {
        var o = EN_PURCHASE_ORDER;
        SeedLoad.rows(dsl, o, List.of(o.ID, o.SUPPLIER_ID, o.UNIT_ID, o.STATUS, o.CREATED_AT), generated.orders(),
                row -> Arrays.asList(row.id(), row.supplierId(), row.unitId(), row.status()
                        .toUpperCase(Locale.ROOT), row.createdAt()));
        var items = new ArrayList<Object[]>();
        for (var order : generated.orders()) {
            for (var i = 0; i < order.items()
                    .size(); i++) {
                var item = order.items()
                        .get(i);
                items.add(new Object[] { order.id(), i + 1, item.productId(), item.quantity(), item.cost() });
            }
        }
        var it = EN_PURCHASE_ORDER_ITEM;
        SeedLoad.rows(dsl, it, List.of(it.ORDER_ID, it.POSITION, it.PRODUCT_ID, it.QUANTITY, it.COST), items,
                Arrays::asList);
        var m = EN_STOCK_MOVEMENT;
        SeedLoad.rows(dsl, m, List.of(m.ID, m.PRODUCT_ID, m.UNIT_ID, m.KIND, m.QUANTITY, m.HAPPENED_AT, m.USER_ID),
                generated.movements(), row -> Arrays.asList(row.id(), row.productId(), row.unitId(), row.kind()
                        .toUpperCase(Locale.ROOT), row.quantity(), row.at(), row.userId()));
        SeedLoad.sequenceAfter(dsl, "sq_purchase_order", "en_purchase_order");
        SeedLoad.sequenceAfter(dsl, "sq_stock_movement", "en_stock_movement");
        return new int[] { generated.orders()
                .size(),
                generated.movements()
                        .size() };
    }

    /** The stock's entries of an order received by the anchor day, one per item, in {@code movements}. */
    private static void receive(Order order, SeedContext ctx, SeedRng rng, List<SeedSchedule.Staff> users,
            SeedCatalog.Catalog catalog, List<Movement> movements) {
        if (!"received".equals(order.status())) {
            return;
        }
        var supplier = catalog.suppliers()
                .get((int) (order.supplierId() - 1));
        var received = order.createdAt()
                .toLocalDate()
                .plusDays(supplier.leadDays());
        if (received.isAfter(ctx.anchor())) {
            return;
        }
        var who = managerOf(users, order.unitId());
        for (var item : order.items()) {
            movements.add(new Movement(0, item.productId(), order.unitId(), "in", item.quantity(), at(received, rng
                    .integer(9 * 60, 16 * 60)), who));
        }
    }
}
