package br.com.wdc.petshop.tests;

import static br.com.wdc.framework.domain.projection.ProjectionValues.PV;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Consumer;

import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

import br.com.wdc.petshop.domain.PetshopTransactions;
import br.com.wdc.petshop.domain.product.Product;
import br.com.wdc.petshop.domain.purchaseorder.PurchaseOrder;
import br.com.wdc.petshop.domain.purchaseorder.PurchaseOrderCriteria;
import br.com.wdc.petshop.domain.purchaseorder.PurchaseOrderItem;
import br.com.wdc.petshop.domain.purchaseorder.PurchaseOrderRepository;
import br.com.wdc.petshop.domain.purchaseorder.PurchaseOrderStatus;
import br.com.wdc.petshop.domain.stockmovement.StockMovement;
import br.com.wdc.petshop.domain.stockmovement.StockMovementCriteria;
import br.com.wdc.petshop.domain.stockmovement.StockMovementKind;
import br.com.wdc.petshop.domain.stockmovement.StockMovementRepository;
import br.com.wdc.petshop.domain.supplier.Supplier;
import br.com.wdc.petshop.domain.supplier.SupplierRepository;
import br.com.wdc.petshop.domain.unit.Unit;
import br.com.wdc.petshop.domain.user.User;

/** The purchase orders and the stock movements over the seeded database. */
public class OrdersRepositoryTest {

    private static TestServer server;

    @BeforeClass
    public static void start() throws Exception {
        server = new TestServer();
    }

    @AfterClass
    public static void stop() throws Exception {
        server.close();
    }

    private static void rolledBack(Consumer<Void> work) {
        PetshopTransactions.BEAN.get()
                .required(tx -> {
                    tx.setRollbackOnly();
                    work.accept(null);
                });
    }

    private static PurchaseOrder withItems() {
        return PurchaseOrderRepository.BEAN.get()
                .newProjection()
                .withItems(PV.singletonList(new PurchaseOrderItem()
                        .withPosition(PV.i32)
                        .withProduct(new Product()
                                .withId(PV.i64)
                                .withName(PV.str))
                        .withQuantity(PV.i32)
                        .withCost(PV.i32), null));
    }

    // :: Purchase orders

    @Test
    public void anOrder_bringsItsItems_inOrder() {
        var orders = PurchaseOrderRepository.BEAN.get();
        var order = orders.fetch(new PurchaseOrderCriteria()
                .withStatus(PurchaseOrderStatus.RECEIVED)
                .withProjection(withItems()), 0, 1)
                .get(0);
        assertTrue(order.items()
                .size() >= 3);
        assertEquals(1, order.items()
                .get(0)
                .position()
                .intValue());
        assertFalse(order.items()
                .get(0)
                .product()
                .name()
                .isEmpty());
    }

    @Test
    public void aSuppliersOrders_comeTheMostRecentFirst() {
        var orders = PurchaseOrderRepository.BEAN.get()
                .fetch(new PurchaseOrderCriteria()
                        .withSupplierId(1L)
                        .withOrderBy(PurchaseOrderCriteria.OrderBy.MOST_RECENT_FIRST), 0, 100);
        assertFalse(orders.isEmpty());
        for (var i = 1; i < orders.size(); i++) {
            assertFalse(orders.get(i)
                    .createdAt()
                    .isAfter(orders.get(i - 1)
                            .createdAt()));
        }
    }

    @Test
    public void theOpenOrderCount_isOfTheOrdersNotReceived() {
        var supplier = SupplierRepository.BEAN.get()
                .fetchById(1L, SupplierRepository.BEAN.get()
                        .newProjection()
                        .withOpenOrderCount(PV.i32));
        var orders = PurchaseOrderRepository.BEAN.get();
        var all = orders.count(new PurchaseOrderCriteria().withSupplierId(1L));
        var received = orders.count(new PurchaseOrderCriteria()
                .withSupplierId(1L)
                .withStatus(PurchaseOrderStatus.RECEIVED));
        assertEquals(all - received, supplier.openOrderCount()
                .intValue());
    }

    @Test
    public void anOrdersItems_areRewrittenWhenTheyChange_andGoWithIt() {
        rolledBack(_ -> {
            var orders = PurchaseOrderRepository.BEAN.get();
            var order = new PurchaseOrder()
                    .withSupplier(new Supplier().withId(1L))
                    .withUnit(new Unit().withId(2L))
                    .withStatus(PurchaseOrderStatus.DRAFT)
                    .withCreatedAt(LocalDateTime.now()
                            .withSecond(0)
                            .withNano(0))
                    .withItems(List.of(new PurchaseOrderItem()
                            .withProduct(new Product().withId(1L))
                            .withQuantity(12)
                            .withCost(300)));
            assertTrue(orders.insert(order));
            var read = orders.fetchById(order.id(), withItems());
            var sent = orders.fetchById(order.id(), withItems())
                    .withStatus(PurchaseOrderStatus.SENT)
                    .withItems(List.of(read.items()
                            .get(0),
                            new PurchaseOrderItem()
                                    .withProduct(new Product().withId(2L))
                                    .withQuantity(6)
                                    .withCost(900)));
            assertTrue(orders.update(sent, read, withItems()));
            var after = orders.fetchById(order.id(), withItems());
            assertEquals(PurchaseOrderStatus.SENT, after.status());
            assertEquals(List.of(1L, 2L), after.items()
                    .stream()
                    .map(item -> item.product()
                            .id())
                    .toList());
            assertEquals(1, orders.delete(new PurchaseOrderCriteria().withOrderId(order.id())));
            assertNull(orders.fetchById(order.id(), null));
        });
    }

    // :: Stock movements

    @Test
    public void aUnitsMovements_comeTheMostRecentFirst_andTheReceiptsAreIn() {
        var movements = StockMovementRepository.BEAN.get();
        var list = movements.fetch(new StockMovementCriteria()
                .withUnitId(1L)
                .withOrderBy(StockMovementCriteria.OrderBy.MOST_RECENT_FIRST), 0, 200);
        assertFalse(list.isEmpty());
        for (var i = 1; i < list.size(); i++) {
            assertFalse(list.get(i)
                    .at()
                    .isAfter(list.get(i - 1)
                            .at()));
        }
        assertTrue(movements.count(new StockMovementCriteria().withKind(StockMovementKind.IN)) > 0);
        var adjustments = movements.fetch(new StockMovementCriteria().withKind(StockMovementKind.ADJUSTMENT), 0, 300);
        assertEquals(300, adjustments.size());
        assertTrue("some take stock away", adjustments.stream()
                .anyMatch(m -> m.quantity() < 0));
    }

    @Test
    public void aMovementsProduct_mayBeGone_andItsKeyStays() {
        rolledBack(_ -> {
            var movements = StockMovementRepository.BEAN.get();
            var movement = new StockMovement()
                    .withProduct(new Product().withId(999_999L))
                    .withUnit(new Unit().withId(1L))
                    .withKind(StockMovementKind.OUT)
                    .withQuantity(1)
                    .withAt(LocalDateTime.of(2026, 1, 2, 10, 0))
                    .withUser(new User().withId(1L));
            assertTrue(movements.insert(movement));
            var read = movements.fetchById(movement.id(), null);
            assertEquals(999_999L, read.product()
                    .id()
                    .longValue());
            assertEquals(StockMovementKind.OUT, read.kind());
            assertEquals(1, movements.delete(new StockMovementCriteria().withMovementId(movement.id())));
        });
    }
}
