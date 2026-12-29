package br.com.wdc.petshop.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import br.com.wdc.framework.api.ActionRunner;
import br.com.wdc.framework.api.Api;
import br.com.wdc.framework.api.ApiError;
import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.commons.lang.SortTerm;
import br.com.wdc.petshop.api.sale.SaleExport;
import br.com.wdc.petshop.api.sale.SaleGet;
import br.com.wdc.petshop.api.sale.SaleQuery;
import br.com.wdc.petshop.api.sale.SaleReceiptGet;
import br.com.wdc.petshop.api.sale.SaleStructs;
import br.com.wdc.petshop.api.sale.SaleStructs.Payment;
import br.com.wdc.petshop.api.sale.SaleStructs.PaymentMethod;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleItemKind;
import br.com.wdc.petshop.api.sale.SaleStructs.SalePeriod;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleSort;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleStatus;
import br.com.wdc.petshop.api.sale.SaleUpdate;
import br.com.wdc.petshop.api.sale.SaleUpdate.SaleChanges;
import br.com.wdc.petshop.api.supplier.PurchaseOrderCreate;
import br.com.wdc.petshop.api.supplier.PurchaseOrderCreate.NewOrder;
import br.com.wdc.petshop.api.supplier.PurchaseOrderQuery;
import br.com.wdc.petshop.api.supplier.PurchaseOrderUpdate;
import br.com.wdc.petshop.api.supplier.PurchaseOrderUpdate.OrderChanges;
import br.com.wdc.petshop.api.supplier.SupplierCreate;
import br.com.wdc.petshop.api.supplier.SupplierDelete;
import br.com.wdc.petshop.api.supplier.SupplierGet;
import br.com.wdc.petshop.api.supplier.SupplierQuery;
import br.com.wdc.petshop.api.supplier.SupplierStructs;
import br.com.wdc.petshop.api.supplier.SupplierStructs.Contact;
import br.com.wdc.petshop.api.supplier.SupplierStructs.OrderItemFields;
import br.com.wdc.petshop.api.supplier.SupplierStructs.OrderItemRow;
import br.com.wdc.petshop.api.supplier.SupplierStructs.PurchaseOrderStatus;
import br.com.wdc.petshop.api.supplier.SupplierStructs.SupplierFields;
import br.com.wdc.petshop.api.supplier.SupplierStructs.SupplierRow;
import br.com.wdc.petshop.api.supplier.SupplierStructs.SupplierSort;
import br.com.wdc.petshop.api.supplier.SupplierUpdate;
import br.com.wdc.petshop.api.user.UserQuery;
import br.com.wdc.petshop.api.user.UserStructs.Profile;
import br.com.wdc.petshop.domain.customer.CustomerRepository;
import br.com.wdc.petshop.domain.stocklevel.StockLevelKey;
import br.com.wdc.petshop.domain.stocklevel.StockLevelRepository;
import br.com.wdc.petshop.presentation.presenter.account.signin.SignInScope;
import org.junit.After;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

/** The subjects {@code supplier}, {@code sale} and {@code user}'s actions, as each profile runs them. */
public class SupplierSaleActionsTest {

    /** A valid CNPJ no seeded supplier has. */
    static final String CNPJ = "11.222.333/0001-81";

    private static TestServer server;

    private PetshopTestApplication app;

    @BeforeClass
    public static void startServer() throws Exception {
        server = new TestServer();
    }

    @AfterClass
    public static void stopServer() throws Exception {
        server.close();
    }

    @After
    public void stop() {
        if (this.app != null) {
            this.app.release();
        }
    }

    private ActionRunner as(String login) {
        if (this.app != null) {
            this.app.release();
        }
        this.app = new PetshopTestApplication();
        this.app.host.startAt("");
        var signIn = (SignInScope) this.app.content();
        signIn.onSignIn.run(login, "petshop");
        assertEquals(0, signIn.error.code());
        return this.app.actions();
    }

    private static void assertFails(ApiError error, Runnable call) {
        var failure = assertThrows(ApiException.class, call::run);
        assertEquals(error.code(), failure.code());
    }

    private static int stockOf(long productId, long unitId) {
        var level = StockLevelRepository.BEAN.get()
                .fetchById(new StockLevelKey(productId, unitId), null);
        return level == null ? 0 : level.quantity();
    }

    // :: Suppliers

    @Test
    public void theSuppliers_searchAndSort() {
        var actions = as("bruno");
        var all = actions.run(new SupplierQuery().withSize(100))
                .page();
        assertTrue(all.totalItems() > 5);
        var names = all.items()
                .stream()
                .map(SupplierRow::name)
                .toList();
        var collator = java.text.Collator.getInstance(java.util.Locale.forLanguageTag("pt-BR"));
        collator.setStrength(java.text.Collator.PRIMARY);
        for (var i = 1; i < names.size(); i++) {
            assertTrue("by name: " + names.get(i - 1) + " / " + names.get(i), collator.compare(names.get(i - 1), names
                    .get(i)) <= 0);
        }

        var byProducts = actions.run(new SupplierQuery()
                .withSort(List.of(SortTerm.desc(SupplierSort.PRODUCT_COUNT)))
                .withSize(100))
                .page()
                .items();
        for (var i = 1; i < byProducts.size(); i++) {
            assertTrue(byProducts.get(i - 1)
                    .productCount() >= byProducts.get(i)
                            .productCount());
        }

        var first = all.items()
                .get(0);
        var found = actions.run(new SupplierQuery().withSearch(first.cnpj()))
                .page()
                .items();
        assertEquals(List.of(first.id()), found.stream()
                .map(SupplierRow::id)
                .toList());
        assertEquals(first, actions.run(new SupplierGet().withSupplierId(first.id()))
                .supplier());
        assertFails(SupplierStructs.Error.SUPPLIER_NOT_FOUND, () -> actions.run(new SupplierGet().withSupplierId(
                999_999L)));
    }

    @Test
    public void aSupplier_isRegisteredChangedAndDeleted_byAManager() {
        var fields = new SupplierFields("  Distribuidora Teste  ", CNPJ, List.of(new Contact("Rita", "(11) 98888-7777",
                "rita@teste.com")), 7);
        assertFails(Api.Error.FORBIDDEN, () -> as("bruno").run(new SupplierCreate().withFields(fields)));

        var actions = as("ana");
        assertFails(SupplierStructs.Error.CNPJ_INVALID, () -> actions.run(new SupplierCreate().withFields(
                new SupplierFields("X", "11.222.333/0001-82", List.of(), 1))));
        assertFails(SupplierStructs.Error.INVALID_NAME, () -> actions.run(new SupplierCreate().withFields(
                new SupplierFields(" ", CNPJ, List.of(), 1))));
        assertFails(SupplierStructs.Error.INVALID_LEAD_DAYS, () -> actions.run(new SupplierCreate().withFields(
                new SupplierFields("X", CNPJ, List.of(), 121))));
        assertFails(SupplierStructs.Error.INVALID_CONTACT, () -> actions.run(new SupplierCreate().withFields(
                new SupplierFields("X", CNPJ, List.of(new Contact("", "", "")), 1))));

        var made = actions.run(new SupplierCreate().withFields(fields))
                .supplier();
        assertEquals("Distribuidora Teste", made.name());
        assertEquals("11222333000181", made.cnpj());
        assertEquals(List.of(new Contact("Rita", "11988887777", "rita@teste.com")), made.contacts());
        assertEquals(0, made.productCount()
                .intValue());
        assertFails(SupplierStructs.Error.CNPJ_TAKEN, () -> actions.run(new SupplierCreate().withFields(fields)));

        var changed = actions.run(new SupplierUpdate()
                .withSupplierId(made.id())
                .withFields(new SupplierFields("Distribuidora Nova", CNPJ, List.of(), 12)))
                .supplier();
        assertEquals("Distribuidora Nova", changed.name());
        assertEquals(List.of(), changed.contacts());
        assertEquals(12, changed.leadDays()
                .intValue());

        assertFails(SupplierStructs.Error.SUPPLIER_IN_USE, () -> actions.run(new SupplierDelete().withSupplierId(1L)));
        actions.run(new SupplierDelete().withSupplierId(made.id()));
        assertFails(SupplierStructs.Error.SUPPLIER_NOT_FOUND, () -> actions.run(new SupplierGet().withSupplierId(made
                .id())));
    }

    // :: Purchase orders

    @Test
    public void aPurchaseOrder_movesForward_andItsItemsGoIntoTheStockOnceReceived() {
        var actions = as("ana");
        var orders = actions.run(new PurchaseOrderQuery().withSupplierId(1L))
                .orders();
        assertFalse(orders.isEmpty());
        for (var i = 1; i < orders.size(); i++) {
            assertTrue("the most recent first", orders.get(i - 1)
                    .createdAt()
                    .compareTo(orders.get(i)
                            .createdAt()) >= 0);
        }
        var anOrder = orders.get(0);
        assertEquals(anOrder.total()
                .intValue(),
                anOrder.items()
                        .stream()
                        .mapToInt(item -> item.quantity() * item.cost())
                        .sum());

        assertFails(SupplierStructs.Error.PRODUCT_NOT_OF_SUPPLIER, () -> actions.run(new PurchaseOrderCreate()
                .withSupplierId(1L)
                .withOrder(new NewOrder(3L, List.of(new OrderItemFields(91L, 1, null))))));
        assertFails(SupplierStructs.Error.INVALID_QUANTITY, () -> actions.run(new PurchaseOrderCreate()
                .withSupplierId(1L)
                .withOrder(new NewOrder(3L, List.of(new OrderItemFields(1L, 0, null))))));
        assertFails(SupplierStructs.Error.UNIT_MISSING, () -> actions.run(new PurchaseOrderCreate()
                .withSupplierId(1L)
                .withOrder(new NewOrder(99L, List.of(new OrderItemFields(1L, 1, null))))));

        var draft = actions.run(new PurchaseOrderCreate()
                .withSupplierId(1L)
                .withOrder(new NewOrder(3L, List.of(new OrderItemFields(1L, 5, null)))))
                .order();
        assertEquals(PurchaseOrderStatus.DRAFT, draft.status());
        assertEquals("the product's cost", 320, draft.items()
                .get(0)
                .cost()
                .intValue());
        assertEquals(1600, draft.total()
                .intValue());

        var edited = actions.run(new PurchaseOrderUpdate()
                .withSupplierId(1L)
                .withOrderId(draft.id())
                .withChanges(new OrderChanges(null, List.of(new OrderItemFields(1L, 4, 300), new OrderItemFields(10L,
                        2, null)))))
                .order();
        assertEquals(List.of(1L, 10L), edited.items()
                .stream()
                .map(OrderItemRow::productId)
                .toList());
        assertEquals(4 * 300 + 2 * 7250, edited.total()
                .intValue());

        var sent = actions.run(new PurchaseOrderUpdate()
                .withSupplierId(1L)
                .withOrderId(draft.id())
                .withChanges(new OrderChanges(PurchaseOrderStatus.SENT, null)))
                .order();
        assertEquals(PurchaseOrderStatus.SENT, sent.status());
        assertFails(SupplierStructs.Error.ORDER_ITEMS, () -> actions.run(new PurchaseOrderUpdate()
                .withSupplierId(1L)
                .withOrderId(draft.id())
                .withChanges(new OrderChanges(null, List.of(new OrderItemFields(1L, 1, null))))));
        assertFails(SupplierStructs.Error.ORDER_BACK, () -> actions.run(new PurchaseOrderUpdate()
                .withSupplierId(1L)
                .withOrderId(draft.id())
                .withChanges(new OrderChanges(PurchaseOrderStatus.DRAFT, null))));
        assertFails(SupplierStructs.Error.ORDER_NOT_FOUND, () -> actions.run(new PurchaseOrderUpdate()
                .withSupplierId(2L)
                .withOrderId(draft.id())
                .withChanges(new OrderChanges(PurchaseOrderStatus.RECEIVED, null))));

        var before1 = stockOf(1L, 3L);
        var before10 = stockOf(10L, 3L);
        var received = actions.run(new PurchaseOrderUpdate()
                .withSupplierId(1L)
                .withOrderId(draft.id())
                .withChanges(new OrderChanges(PurchaseOrderStatus.RECEIVED, null)))
                .order();
        assertEquals(PurchaseOrderStatus.RECEIVED, received.status());
        assertEquals(before1 + 4, stockOf(1L, 3L));
        assertEquals(before10 + 2, stockOf(10L, 3L));

        // receiving again moves nothing
        actions.run(new PurchaseOrderUpdate()
                .withSupplierId(1L)
                .withOrderId(draft.id())
                .withChanges(new OrderChanges(PurchaseOrderStatus.RECEIVED, null)));
        assertEquals(before1 + 4, stockOf(1L, 3L));
    }

    // :: Sales

    @Test
    public void theSales_filterByUnitPeriodAndStatus_sortAndSumThePaidOnes() {
        var actions = as("ana");
        var today = LocalDate.now();
        var month = actions.run(new SaleQuery()
                .withPeriod(SalePeriod.DAYS30)
                .withUnitId(2L)
                .withSort(List.of(SortTerm.desc(SaleSort.TOTAL)))
                .withSize(100))
                .page();
        assertTrue(month.totalItems() > 0);
        assertTrue(month.sum() > 0);
        for (var i = 0; i < month.items()
                .size(); i++) {
            var sale = month.items()
                    .get(i);
            assertEquals(2L, sale.unitId()
                    .longValue());
            assertFalse(LocalDate.parse(sale.at()
                    .substring(0, 10))
                    .isBefore(today.minusDays(29)));
            assertNotSame(SaleStatus.DRAFT, sale.status());
            if (i > 0) {
                assertTrue(month.items()
                        .get(i - 1)
                        .total() >= sale.total());
            }
        }

        var cancelled = actions.run(new SaleQuery()
                .withPeriod(SalePeriod.MONTHS6)
                .withStatus(SaleStatus.CANCELLED)
                .withSize(10))
                .page();
        assertTrue(cancelled.totalItems() > 0);
        assertTrue(cancelled.items()
                .stream()
                .allMatch(sale -> sale.status() == SaleStatus.CANCELLED));
        assertEquals("no paid ones' sum", 0, cancelled.sum()
                .intValue());

        var pix = actions.run(new SaleQuery()
                .withPeriod(SalePeriod.DAYS7)
                .withMethod(PaymentMethod.PIX)
                .withSize(100))
                .page();
        assertTrue(pix.items()
                .stream()
                .allMatch(sale -> sale.methods()
                        .contains(PaymentMethod.PIX)));

        var export = actions.run(new SaleExport()
                .withPeriod(SalePeriod.DAYS30)
                .withUnitId(2L)
                .withSort(List.of(SortTerm.desc(SaleSort.TOTAL))))
                .rows();
        assertEquals(month.totalItems(), export.total());
        assertEquals(month.sum(), export.sum());
        assertEquals(Math.min(export.total(), SaleExport.MOST), export.items()
                .size());
        assertEquals(month.items()
                .get(0),
                export.items()
                        .get(0));

        var bruno = as("bruno");
        assertFails(SaleStructs.Error.UNIT_NOT_YOURS, () -> bruno.run(new SaleQuery().withUnitId(2L)));
        var brunos = bruno.run(new SaleQuery()
                .withPeriod(SalePeriod.DAYS7)
                .withSize(100))
                .page();
        assertTrue(brunos.items()
                .stream()
                .allMatch(sale -> sale.unitId() == 1L));
    }

    @Test
    public void aSale_showsItsItems_andAPaidOne_isRefundedByAManagerAlone() {
        var actions = as("ana");
        var onAccount = actions.run(new SaleQuery()
                .withUnitId(3L)
                .withPeriod(SalePeriod.MONTHS6)
                .withMethod(PaymentMethod.ON_ACCOUNT)
                .withStatus(SaleStatus.PAID)
                .withSort(List.of(SortTerm.asc(SaleSort.ID)))
                .withSize(1))
                .page()
                .items()
                .get(0);
        var detail = actions.run(new SaleGet().withSaleId(onAccount.id()))
                .sale();
        assertEquals(onAccount, detail.sale());
        assertFalse(detail.items()
                .isEmpty());
        assertTrue(detail.items()
                .stream()
                .noneMatch(item -> item.name()
                        .isEmpty()));
        assertEquals(onAccount.itemCount()
                .intValue(),
                detail.items()
                        .stream()
                        .mapToInt(item -> item.quantity())
                        .sum());
        assertFails(SaleStructs.Error.SALE_NOT_FOUND, () -> as("bruno").run(new SaleGet().withSaleId(onAccount
                .id())));

        var receipt = new String(as("elisa").run(new SaleReceiptGet().withSaleId(onAccount.id()))
                .receipt(), StandardCharsets.UTF_8);
        assertTrue(receipt.startsWith("<!doctype html>"));
        assertTrue(receipt.contains("Patas &amp; Cia"));
        assertTrue(receipt.contains(onAccount.sellerName()));

        assertFails(SaleStructs.Error.CANCEL_MANAGER_ONLY, () -> as("elisa").run(new SaleUpdate()
                .withSaleId(onAccount
                        .id())
                .withChanges(new SaleChanges(SaleStatus.CANCELLED, null, null))));

        Map<Long, Integer> before = new HashMap<>();
        Map<Long, Integer> sold = new HashMap<>();
        for (var item : detail.items()) {
            if (item.kind() == SaleItemKind.PRODUCT) {
                before.putIfAbsent(item.refId(), stockOf(item.refId(), 3L));
                sold.merge(item.refId(), item.quantity(), Integer::sum);
            }
        }
        var credit = onAccount.payments()
                .stream()
                .filter(payment -> payment.method() == PaymentMethod.ON_ACCOUNT)
                .mapToInt(Payment::amount)
                .sum();
        var customers = CustomerRepository.BEAN.get();
        var balance = customers.fetchById(onAccount.customerId(), null)
                .balance();

        var refunded = as("ana").run(new SaleUpdate()
                .withSaleId(onAccount.id())
                .withChanges(new SaleChanges(SaleStatus.CANCELLED, null, null)))
                .sale();
        assertEquals(SaleStatus.CANCELLED, refunded.sale()
                .status());
        for (var entry : sold.entrySet()) {
            assertEquals(before.get(entry.getKey()) + entry.getValue(), stockOf(entry.getKey(), 3L));
        }
        assertEquals(balance + credit, customers.fetchById(onAccount.customerId(), null)
                .balance()
                .intValue());
        assertFails(SaleStructs.Error.ALREADY_CANCELLED, () -> this.app.actions()
                .run(new SaleUpdate()
                        .withSaleId(onAccount.id())
                        .withChanges(new SaleChanges(SaleStatus.CANCELLED, null, null))));
        assertFails(Api.Error.FORBIDDEN, () -> as("carla").run(new SaleUpdate()
                .withSaleId(onAccount.id())
                .withChanges(new SaleChanges(SaleStatus.CANCELLED, null, null))));
    }

    // :: Users

    @Test
    public void theUsers_byName() {
        var users = as("davi").run(new UserQuery())
                .users();
        assertEquals(24, users.size());
        var ana = users.stream()
                .filter(user -> "ana".equals(user.login()))
                .findFirst()
                .orElseThrow();
        assertEquals(Profile.MANAGER, ana.profile());
        assertEquals(List.of(1L, 2L, 3L, 4L), ana.unitIds());
    }
}
