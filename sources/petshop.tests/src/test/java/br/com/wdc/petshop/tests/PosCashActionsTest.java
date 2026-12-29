package br.com.wdc.petshop.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;

import br.com.wdc.framework.api.ActionRunner;
import br.com.wdc.framework.api.Api;
import br.com.wdc.framework.api.ApiError;
import br.com.wdc.framework.api.ApiException;
import br.com.wdc.petshop.api.cash.CashMovementCreate;
import br.com.wdc.petshop.api.cash.CashMovementCreate.NewMovement;
import br.com.wdc.petshop.api.cash.CashRegisterClose;
import br.com.wdc.petshop.api.cash.CashRegisterClose.Closing;
import br.com.wdc.petshop.api.cash.CashRegisterCreate;
import br.com.wdc.petshop.api.cash.CashRegisterCreate.NewRegister;
import br.com.wdc.petshop.api.cash.CashRegisterGet;
import br.com.wdc.petshop.api.cash.CashRegisterQuery;
import br.com.wdc.petshop.api.cash.CashStructs;
import br.com.wdc.petshop.api.cash.CashStructs.CashMovementKind;
import br.com.wdc.petshop.api.cash.CashStructs.CashSummary;
import br.com.wdc.petshop.api.cash.CashStructs.MethodTotal;
import br.com.wdc.petshop.api.cash.CashStructs.Movement;
import br.com.wdc.petshop.api.catalog.CatalogStructs.ProductRow;
import br.com.wdc.petshop.api.catalog.ProductQuery;
import br.com.wdc.petshop.api.customer.CustomerQuery;
import br.com.wdc.petshop.api.impl.Pace;
import br.com.wdc.petshop.api.pet.PetStructs.AnimalSize;
import br.com.wdc.petshop.api.sale.PaymentAuthorize;
import br.com.wdc.petshop.api.sale.PaymentAuthorize.Payments;
import br.com.wdc.petshop.api.sale.SaleCreate;
import br.com.wdc.petshop.api.sale.SaleCreate.NewSale;
import br.com.wdc.petshop.api.sale.SaleStructs;
import br.com.wdc.petshop.api.sale.SaleStructs.Payment;
import br.com.wdc.petshop.api.sale.SaleStructs.PaymentMethod;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleDetail;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleItemInput;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleItemKind;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleStatus;
import br.com.wdc.petshop.api.sale.SaleUpdate;
import br.com.wdc.petshop.api.sale.SaleUpdate.CustomerChoice;
import br.com.wdc.petshop.api.sale.SaleUpdate.SaleChanges;
import br.com.wdc.petshop.api.service.ServiceQuery;
import br.com.wdc.petshop.api.service.ServiceStructs.ServiceCategory;
import br.com.wdc.petshop.api.service.ServiceStructs.ServiceRow;
import br.com.wdc.petshop.api.service.ServiceStructs.SizePrice;
import br.com.wdc.petshop.domain.customer.CustomerRepository;
import br.com.wdc.petshop.domain.stocklevel.StockLevelKey;
import br.com.wdc.petshop.domain.stocklevel.StockLevelRepository;
import br.com.wdc.petshop.presentation.presenter.account.signin.SignInScope;
import org.junit.After;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

/** The point of sale's and the cash register's actions (subjects {@code sale}, {@code service} and {@code cash}). */
public class PosCashActionsTest {

    /** Elisa, the cashier, works at unit 3 alone. */
    static final long UNIT = 3L;

    /** Where the drafts' test sells: another unit, with a register of its own today. */
    static final long OTHER = 2L;

    private static TestServer server;

    private PetshopTestApplication app;

    @BeforeClass
    public static void startServer() throws Exception {
        server = new TestServer();
        // the issuer's wait passes at once
        Pace.set(0);
    }

    @AfterClass
    public static void stopServer() throws Exception {
        Pace.set(1);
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

    /** An active product the unit has at least {@code least} of, priced with cents to spare for a discount. */
    private static ProductRow productWithStock(ActionRunner actions, long unitId, int least) {
        return actions.run(new ProductQuery()
                .withUnitId(unitId)
                .withActive(true)
                .withSize(100))
                .page()
                .items()
                .stream()
                .filter(row -> row.stock() >= least && row.price() > 1000)
                .findFirst()
                .orElseThrow();
    }

    private static SaleDetail draft(ActionRunner actions, long unitId, Long customerId) {
        return actions.run(new SaleCreate().withSale(new NewSale(unitId, customerId)))
                .sale();
    }

    private static SaleDetail items(ActionRunner actions, long saleId, SaleItemInput... items) {
        return actions.run(new SaleUpdate()
                .withSaleId(saleId)
                .withChanges(new SaleChanges(null, List.of(items), null)))
                .sale();
    }

    private static SaleDetail pay(ActionRunner actions, long saleId, Payment... payments) {
        return actions.run(new PaymentAuthorize()
                .withSaleId(saleId)
                .withPayments(new Payments(List.of(payments))))
                .sale();
    }

    // :: Services

    @Test
    public void theServices_byCategory_withAPriceForEachSize() {
        var services = as("elisa").run(new ServiceQuery())
                .services();
        assertFalse(services.isEmpty());
        var categories = List.of(ServiceCategory.BATH, ServiceCategory.GROOMING, ServiceCategory.BATH_GROOMING,
                ServiceCategory.BEAUTY_CARE, ServiceCategory.CONSULTATION, ServiceCategory.VACCINATION,
                ServiceCategory.BOARDING);
        for (var i = 1; i < services.size(); i++) {
            assertTrue(categories.indexOf(services.get(i - 1)
                    .category()) <= categories.indexOf(
                            services.get(i)
                                    .category()));
        }
        assertTrue(services.stream()
                .allMatch(service -> service.prices()
                        .stream()
                        .map(SizePrice::size)
                        .toList()
                        .equals(List.of(AnimalSize.S, AnimalSize.M, AnimalSize.L, AnimalSize.XL))));
    }

    // :: The day: open, sell, move, close

    @Test
    public void aDay_atTheRegister() {
        var actions = as("elisa");
        var history = actions.run(new CashRegisterQuery())
                .registers();
        assertFalse("the last 30 days of the user's first unit", history.isEmpty());
        assertTrue(history.stream()
                .allMatch(register -> register.unitId() == UNIT));
        assertTrue("the most recent first", history.get(0)
                .date()
                .compareTo(history.get(history.size() - 1)
                        .date()) > 0);
        assertFails(CashStructs.Error.UNIT_NOT_YOURS, () -> actions.run(new CashRegisterQuery().withUnitId(1L)));

        var product = productWithStock(actions, UNIT, 3);
        var sale = draft(actions, UNIT, null);
        assertEquals(SaleStatus.DRAFT, sale.sale()
                .status());
        assertEquals("elisa's", "Elisa", sale.sale()
                .sellerName()
                .split(" ")[0]);
        sale = items(actions, sale.sale()
                .id(), new SaleItemInput(SaleItemKind.PRODUCT, product.id(), 2, null, null));
        var saleId = sale.sale()
                .id();
        assertEquals(2 * product.price(), sale.sale()
                .total()
                .intValue());

        // the seed opens today's register when the unit opened already: a sale needs it open
        var today = actions.run(new CashRegisterQuery()
                .withUnitId(UNIT)
                .withDate(java.time.LocalDate.now()
                        .toString()))
                .registers();
        assertFails(Api.Error.FORBIDDEN, () -> as("bruno").run(new CashRegisterCreate().withRegister(new NewRegister(
                1L, 20_000))));
        var cashier = as("elisa");
        CashSummary register;
        if (today.isEmpty()) {
            assertFails(SaleStructs.Error.REGISTER_CLOSED,
                    () -> pay(cashier, saleId, new Payment(PaymentMethod.CASH, 2 * product
                            .price(), 1)));
            register = cashier.run(new CashRegisterCreate().withRegister(new NewRegister(UNIT, 20_000)))
                    .register();
            assertEquals(20_000, register.expected()
                    .intValue());
        } else {
            register = today.get(0);
        }
        assertNull(register.closing());
        assertFails(CashStructs.Error.ALREADY_OPEN, () -> cashier.run(new CashRegisterCreate().withRegister(
                new NewRegister(UNIT, 100))));

        var start = register;
        var before = stockOf(product.id(), UNIT);
        var paid = pay(cashier, saleId, new Payment(PaymentMethod.CASH, 2 * product.price(), 1));
        assertEquals(SaleStatus.PAID, paid.sale()
                .status());
        assertEquals(before - 2, stockOf(product.id(), UNIT));
        assertFails(SaleStructs.Error.ALREADY_CLOSED,
                () -> pay(cashier, saleId, new Payment(PaymentMethod.CASH, 2 * product
                        .price(), 1)));
        assertFails(SaleStructs.Error.DRAFT_ONLY, () -> items(cashier, saleId));

        register = cashier.run(new CashRegisterGet().withRegisterId(register.id()))
                .register();
        assertEquals(start.saleCount() + 1, register.saleCount()
                .intValue());
        assertEquals(start.cashSales() + 2 * product.price(), register.cashSales()
                .intValue());
        assertEquals(cashSalesOf(start, PaymentMethod.CASH) + 2 * product.price(),
                cashSalesOf(register, PaymentMethod.CASH));
        var expected = start.expected() + 2 * product.price();
        assertEquals(expected, register.expected()
                .intValue());
        var registerId = register.id();
        var movements = register.movements()
                .size();

        assertFails(CashStructs.Error.WITHDRAWAL_TOO_HIGH, () -> cashier.run(new CashMovementCreate()
                .withRegisterId(
                        registerId)
                .withMovement(new NewMovement(CashMovementKind.WITHDRAWAL, expected + 1, null))));
        cashier.run(new CashMovementCreate()
                .withRegisterId(registerId)
                .withMovement(new NewMovement(CashMovementKind.TOP_UP, 5_000, "  troco extra ")));
        register = cashier.run(new CashMovementCreate()
                .withRegisterId(registerId)
                .withMovement(new NewMovement(CashMovementKind.WITHDRAWAL, 3_000, null)))
                .register();
        assertEquals(expected + 5_000 - 3_000, register.expected()
                .intValue());
        assertEquals(List.of(CashMovementKind.TOP_UP, CashMovementKind.WITHDRAWAL), register.movements()
                .subList(movements, movements + 2)
                .stream()
                .map(Movement::kind)
                .toList());
        assertEquals("troco extra", register.movements()
                .get(movements)
                .note());

        // a draft left on the day: the closing asks to be forced
        var left = draft(cashier, UNIT, null);
        var close = new CashRegisterClose()
                .withRegisterId(registerId)
                .withClosing(new Closing(1_000, null));
        var failure = assertThrows(ApiException.class, () -> cashier.run(close));
        assertEquals(CashStructs.Error.DRAFT_SALES.code(), failure.code());
        assertEquals("1", failure.params()
                .get("count"));
        var counted = expected + 5_000 - 3_000 - 250;
        var closed = cashier.run(new CashRegisterClose()
                .withRegisterId(registerId)
                .withClosing(new Closing(counted, true)))
                .register();
        assertEquals(counted, closed.closing()
                .intValue());
        assertEquals(-250, closed.difference()
                .intValue());
        assertFails(CashStructs.Error.ALREADY_CLOSED, () -> cashier.run(new CashMovementCreate()
                .withRegisterId(
                        registerId)
                .withMovement(new NewMovement(CashMovementKind.TOP_UP, 100, null))));
        cashier.run(new SaleUpdate()
                .withSaleId(left.sale()
                        .id())
                .withChanges(new SaleChanges(SaleStatus.CANCELLED, null, null)));
    }

    private static int cashSalesOf(CashSummary register, PaymentMethod method) {
        return register.byMethod()
                .stream()
                .filter(total -> total.method() == method)
                .mapToInt(MethodTotal::amount)
                .sum();
    }

    // :: The draft and its payment

    @Test
    public void aDraft_takesTheCatalogsPrices_andItsPaymentIsChecked() {
        var actions = as("ana");
        var product = productWithStock(actions, OTHER, 2);
        ServiceRow service = actions.run(new ServiceQuery())
                .services()
                .stream()
                .filter(each -> each.category() != ServiceCategory.BOARDING)
                .findFirst()
                .orElseThrow();
        int priceL = service.prices()
                .get(2)
                .cents();
        int priceM = service.prices()
                .get(1)
                .cents();
        var customerId = actions.run(new CustomerQuery().withSize(1))
                .page()
                .items()
                .get(0)
                .id();

        var sale = actions.run(new SaleCreate().withSale(new NewSale(OTHER, null)))
                .sale();
        var saleId = sale.sale()
                .id();
        assertFails(SaleStructs.Error.UNIT_NOT_YOURS, () -> as("elisa").run(new SaleCreate().withSale(new NewSale(1L,
                null))));
        var ana = as("ana");
        assertFails(SaleStructs.Error.CUSTOMER_MISSING, () -> ana.run(new SaleCreate().withSale(new NewSale(OTHER,
                999_999L))));
        assertFails(SaleStructs.Error.DISCOUNT_TOO_HIGH,
                () -> items(ana, saleId, new SaleItemInput(SaleItemKind.PRODUCT, product
                        .id(), 1, product.price() + 1, null)));
        assertFails(SaleStructs.Error.PRODUCT_MISSING,
                () -> items(ana, saleId, new SaleItemInput(SaleItemKind.PRODUCT, 999_999L,
                        1, null, null)));

        sale = items(ana, saleId, new SaleItemInput(SaleItemKind.PRODUCT, product.id(), 1, 100, null),
                new SaleItemInput(
                        SaleItemKind.SERVICE, service.id(), 1, null, AnimalSize.L));
        assertEquals(product.price() - 100 + priceL, sale.sale()
                .total()
                .intValue());
        // the whole list again: the service with no size keeps the price it had
        sale = items(ana, saleId, new SaleItemInput(SaleItemKind.PRODUCT, product.id(), 2, 100, null),
                new SaleItemInput(
                        SaleItemKind.SERVICE, service.id(), 1, null, null));
        assertEquals(priceL, sale.items()
                .get(1)
                .price()
                .intValue());
        sale = items(ana, saleId, new SaleItemInput(SaleItemKind.SERVICE, service.id(), 1, null, null));
        assertEquals("another position: M's price", priceM, sale.items()
                .get(0)
                .price()
                .intValue());
        sale = ana.run(new SaleUpdate()
                .withSaleId(saleId)
                .withChanges(new SaleChanges(null, null, new CustomerChoice(customerId))))
                .sale();
        assertEquals(customerId, sale.sale()
                .customerId());
        sale = ana.run(new SaleUpdate()
                .withSaleId(saleId)
                .withChanges(new SaleChanges(null, null, new CustomerChoice(null))))
                .sale();
        assertNull(sale.sale()
                .customerId());

        // the register, for the payments
        if (ana.run(new CashRegisterQuery()
                .withUnitId(OTHER)
                .withDate(java.time.LocalDate.now()
                        .toString()))
                .registers()
                .isEmpty()) {
            ana.run(new CashRegisterCreate().withRegister(new NewRegister(OTHER, 10_000)));
        }
        // a total ending in 13 cents: the card is declined, and nothing is written
        var cents = product.price() % 100;
        var discount = (cents - 13 + 100) % 100;
        sale = items(ana, saleId, new SaleItemInput(SaleItemKind.PRODUCT, product.id(), 1, discount, null));
        var total = sale.sale()
                .total();
        assertEquals(13, total % 100);
        var stock = stockOf(product.id(), OTHER);
        assertFails(SaleStructs.Error.PAYMENT_SUM,
                () -> pay(ana, saleId, new Payment(PaymentMethod.PIX, total - 1, 1)));
        assertFails(SaleStructs.Error.INSTALLMENTS_CREDIT,
                () -> pay(ana, saleId, new Payment(PaymentMethod.DEBIT, total, 3)));
        assertFails(SaleStructs.Error.CREDIT_NEEDS_CUSTOMER,
                () -> pay(ana, saleId, new Payment(PaymentMethod.ON_ACCOUNT, total,
                        1)));
        assertFails(SaleStructs.Error.PAYMENT_REQUIRED, () -> pay(ana, saleId));
        assertFails(SaleStructs.Error.CARD_DECLINED,
                () -> pay(ana, saleId, new Payment(PaymentMethod.CREDIT, total, 2)));
        assertEquals(stock, stockOf(product.id(), OTHER));
        assertEquals(SaleStatus.DRAFT, ana.run(new br.com.wdc.petshop.api.sale.SaleGet().withSaleId(saleId))
                .sale()
                .sale()
                .status());

        // not enough stock
        if (stock < 999) {
            items(ana, saleId, new SaleItemInput(SaleItemKind.PRODUCT, product.id(), stock + 1, null, null));
            var moreThanStock = new Payment(PaymentMethod.PIX, (stock + 1) * product.price(), 1);
            var short_ = assertThrows(ApiException.class, () -> pay(ana, saleId, moreThanStock));
            assertEquals(SaleStructs.Error.STOCK_SHORT.code(), short_.code());
            assertEquals(String.valueOf(stock), short_.params()
                    .get("quantity"));
        }

        // store credit: the customer's balance owes it
        items(ana, saleId, new SaleItemInput(SaleItemKind.PRODUCT, product.id(), 1, null, null));
        ana.run(new SaleUpdate()
                .withSaleId(saleId)
                .withChanges(new SaleChanges(null, null, new CustomerChoice(customerId))));
        var balance = CustomerRepository.BEAN.get()
                .fetchById(customerId, null)
                .balance();
        var paid = pay(ana, saleId, new Payment(PaymentMethod.ON_ACCOUNT, 1000, 1),
                new Payment(PaymentMethod.CREDIT, product.price() - 1000,
                        3));
        assertEquals(List.of(PaymentMethod.ON_ACCOUNT, PaymentMethod.CREDIT), paid.sale()
                .methods());
        assertEquals(balance - 1000, CustomerRepository.BEAN.get()
                .fetchById(customerId, null)
                .balance()
                .intValue());
        assertEquals(stock - 1, stockOf(product.id(), OTHER));
    }

    // :: The issuer's wait, reported

    @Test
    public void aCardPayment_reportsTheIssuersWait_inTheProcess_andOverRest() {
        var ana = as("ana");
        if (ana.run(new CashRegisterQuery()
                .withUnitId(OTHER)
                .withDate(java.time.LocalDate.now()
                        .toString()))
                .registers()
                .isEmpty()) {
            ana.run(new CashRegisterCreate().withRegister(new NewRegister(OTHER, 10_000)));
        }
        var product = productWithStock(ana, OTHER, 2);
        // a total not ending in 13 cents: the card is not declined
        var discount = product.price() % 100 == 13 ? 1 : null;
        Pace.set(0.05);
        try {
            var local = draft(ana, OTHER, null);
            var total = items(ana, local.sale()
                    .id(), new SaleItemInput(SaleItemKind.PRODUCT, product.id(), 1, discount, null)).sale()
                            .total();
            var reports = new ArrayList<Integer>();
            var paid = ana.run(new PaymentAuthorize()
                    .withSaleId(local.sale()
                            .id())
                    .withPayments(new Payments(List.of(new Payment(PaymentMethod.DEBIT, total, 1)))),
                    report -> reports.add(report
                            .percent()));
            assertEquals(SaleStatus.PAID, paid.sale()
                    .sale()
                    .status());
            assertFalse(reports.isEmpty());
            assertEquals("the wait's end", 100, reports.get(reports.size() - 1)
                    .intValue());
            for (var i = 1; i < reports.size(); i++) {
                assertTrue(reports.toString(), reports.get(i - 1) <= reports.get(i));
            }

            // over REST the payment is a task the runner follows: its reports, merged, and the answer
            var rest = server.clientSession();
            try {
                rest.signIn("ana", "petshop");
                var sale = draft(rest.actions(), OTHER, null);
                total = items(rest.actions(), sale.sale()
                        .id(), new SaleItemInput(SaleItemKind.PRODUCT, product.id(), 1, discount, null)).sale()
                                .total();
                var followed = new ArrayList<Integer>();
                var overRest = rest.actions()
                        .run(new PaymentAuthorize()
                                .withSaleId(sale.sale()
                                        .id())
                                .withPayments(new Payments(List.of(new Payment(PaymentMethod.CREDIT, total, 2)))),
                                report -> followed.add(report.percent()));
                assertEquals(SaleStatus.PAID, overRest.sale()
                        .sale()
                        .status());
                assertTrue(followed.toString(), followed.stream()
                        .allMatch(percent -> percent >= 0 && percent <= 100));
            } finally {
                rest.signOut();
            }
        } finally {
            Pace.set(0);
        }
    }
}
