package br.com.wdc.petshop.tests;

import static br.com.wdc.framework.domain.projection.ProjectionValues.PV;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.function.Consumer;

import br.com.wdc.framework.domain.criteria.Criterion;
import br.com.wdc.framework.domain.exception.InvalidRequestException;
import br.com.wdc.petshop.domain.PetshopAmbient;
import br.com.wdc.petshop.domain.PetshopTransactions;
import br.com.wdc.petshop.domain.TranslatedText;
import br.com.wdc.petshop.domain.cashregister.CashMovement;
import br.com.wdc.petshop.domain.cashregister.CashMovementKind;
import br.com.wdc.petshop.domain.cashregister.CashRegister;
import br.com.wdc.petshop.domain.cashregister.CashRegisterCriteria;
import br.com.wdc.petshop.domain.cashregister.CashRegisterRepository;
import br.com.wdc.petshop.domain.cashregister.ExpectedCash;
import br.com.wdc.petshop.domain.category.Category;
import br.com.wdc.petshop.domain.category.CategoryCriteria;
import br.com.wdc.petshop.domain.category.CategoryRepository;
import br.com.wdc.petshop.domain.category.CategoryRoots;
import br.com.wdc.petshop.domain.customer.Customer;
import br.com.wdc.petshop.domain.customer.CustomerCriteria;
import br.com.wdc.petshop.domain.customer.CustomerRepository;
import br.com.wdc.petshop.domain.customer.CustomerSituation;
import br.com.wdc.petshop.domain.product.Product;
import br.com.wdc.petshop.domain.sale.PaymentMethod;
import br.com.wdc.petshop.domain.sale.Sale;
import br.com.wdc.petshop.domain.sale.SaleCriteria;
import br.com.wdc.petshop.domain.sale.SaleItem;
import br.com.wdc.petshop.domain.sale.SaleItemKind;
import br.com.wdc.petshop.domain.sale.SalePayment;
import br.com.wdc.petshop.domain.sale.SaleRepository;
import br.com.wdc.petshop.domain.sale.SaleStatus;
import br.com.wdc.petshop.domain.sale.SaleTotals;
import br.com.wdc.petshop.domain.service.Service;
import br.com.wdc.petshop.domain.unit.Unit;
import br.com.wdc.petshop.domain.user.User;
import br.com.wdc.petshop.i18n.PetshopMessages.Language;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

/** The sales and the cash registers over the seeded database. */
public class SalesRepositoryTest {

    private static TestServer server;

    private static LocalDate today;

    @BeforeClass
    public static void start() throws Exception {
        server = new TestServer();
        today = LocalDate.now();
    }

    @AfterClass
    public static void stop() throws Exception {
        server.close();
    }

    private static PetshopAmbient in(Language language) {
        return PetshopAmbient.of(language, today);
    }

    private static SaleRepository sales(Language language) {
        return SaleRepository.BEAN.get()
                .with(in(language));
    }

    private static CashRegisterRepository registers(Language language) {
        return CashRegisterRepository.BEAN.get()
                .with(in(language));
    }

    private static void rolledBack(Consumer<Void> work) {
        PetshopTransactions.BEAN.get()
                .required(tx -> {
                    tx.setRollbackOnly();
                    work.accept(null);
                });
    }

    private static Sale withLines() {
        return sales(Language.PT_BR).newProjection()
                .withItemCount(PV.i32)
                .withItems(PV.singletonList(new SaleItem()
                        .withPosition(PV.i32)
                        .withKind(SaleItemKind.PRODUCT)
                        .withRefId(PV.i64)
                        .withProduct(new Product()
                                .withId(PV.i64)
                                .withName(PV.str))
                        .withService(new Service()
                                .withId(PV.i64)
                                .withName(PV.str))
                        .withQuantity(PV.i32)
                        .withPrice(PV.i32)
                        .withDiscount(PV.i32), null))
                .withPayments(PV.singletonList(new SalePayment()
                        .withMethod(PaymentMethod.CASH)
                        .withAmount(PV.i32)
                        .withInstallments(PV.i32), null));
    }

    // :: Sales

    @Test
    public void aSale_bringsItsItems_eachWithItsProductOrService_andItsTotal() {
        var sale = sales(Language.PT_BR).fetchById(1L, withLines());
        assertEquals(SaleTotals.totalOf(sale.items()), sale.total()
                .intValue());
        assertEquals(sale.items()
                .stream()
                .mapToInt(SaleItem::quantity)
                .sum(),
                sale.itemCount()
                        .intValue());
        for (var item : sale.items()) {
            if (item.kind() == SaleItemKind.PRODUCT) {
                assertEquals(item.refId(), item.product()
                        .id());
                assertNull(item.service());
            } else {
                assertEquals(item.refId(), item.service()
                        .id());
                assertNull(item.product());
            }
        }
        assertEquals(sale.total()
                .intValue(),
                sale.payments()
                        .stream()
                        .mapToInt(SalePayment::amount)
                        .sum());
    }

    @Test
    public void theRow_bringsTheNames() {
        var repo = sales(Language.EN_US);
        var row = repo.fetch(new SaleCriteria()
                .withCustomerId(Criterion::isNotNull)
                .withProjection(repo.rowProjection()), 0, 1)
                .get(0);
        assertFalse(row.unit()
                .name()
                .isEmpty());
        assertFalse(row.seller()
                .name()
                .isEmpty());
        assertFalse(row.customer()
                .name()
                .isEmpty());
        assertFalse(row.payments()
                .isEmpty());
    }

    @Test
    public void theCriteria_reachTheItemsThePaymentsAndTheNames() {
        var repo = sales(Language.EN_US);
        var withProduct = repo.fetch(new SaleCriteria()
                .withProductId(1L)
                .withProjection(withLines()), 0, 1000);
        assertFalse(withProduct.isEmpty());
        assertTrue(withProduct.stream()
                .allMatch(s -> s.items()
                        .stream()
                        .anyMatch(i -> i.kind() == SaleItemKind.PRODUCT && i.refId() == 1L)));
        var onAccount = repo.count(new SaleCriteria().withPaymentMethod(PaymentMethod.ON_ACCOUNT));
        assertTrue(onAccount > 0 && onAccount < repo.count(new SaleCriteria()));

        var sale = repo.fetch(new SaleCriteria()
                .withCustomerId(Criterion::isNotNull)
                .withProjection(repo.rowProjection()), 0, 1)
                .get(0);
        var surname = sale.customer()
                .name()
                .split(" ")[1];
        assertTrue(repo.fetch(new SaleCriteria()
                .withSearch(surname.toLowerCase())
                .withProjection(repo.newProjection()), 0, 1000)
                .stream()
                .anyMatch(s -> s.id()
                        .equals(sale.id())));
    }

    @Test
    public void aCustomersHistory_comesTheMostRecentFirst() {
        var history = sales(Language.EN_US).fetch(new SaleCriteria()
                .withCustomerId(1L)
                .withOrderBy(SaleCriteria.OrderBy.MOST_RECENT_FIRST), 0, 100);
        for (var i = 1; i < history.size(); i++) {
            assertFalse(history.get(i)
                    .at()
                    .isAfter(history.get(i - 1)
                            .at()));
        }
    }

    @Test
    public void aSalesLists_areRewrittenWhenTheyChange_andGoWithIt() {
        rolledBack(_ -> {
            var repo = sales(Language.EN_US);
            var items = List.of(new SaleItem()
                    .withKind(SaleItemKind.PRODUCT)
                    .withRefId(1L)
                    .withQuantity(2)
                    .withPrice(1000)
                    .withDiscount(0));
            var sale = new Sale()
                    .withUnit(new Unit().withId(1L))
                    .withSeller(new User().withId(3L))
                    .withStatus(SaleStatus.DRAFT)
                    .withItems(items)
                    .withPayments(List.of())
                    .withTotal(SaleTotals.totalOf(items))
                    .withAt(LocalDateTime.now()
                            .withSecond(0)
                            .withNano(0));
            assertTrue(repo.insert(sale));
            var read = repo.fetchById(sale.id(), withLines());
            assertNull("an anonymous sale", read.customer());
            var paid = repo.fetchById(sale.id(), withLines())
                    .withStatus(SaleStatus.PAID)
                    .withPayments(List.of(new SalePayment()
                            .withMethod(PaymentMethod.PIX)
                            .withAmount(2000)
                            .withInstallments(1)));
            assertTrue(repo.update(paid, read, withLines()));
            var after = repo.fetchById(sale.id(), withLines());
            assertEquals(SaleStatus.PAID, after.status());
            assertEquals(PaymentMethod.PIX, after.payments()
                    .get(0)
                    .method());
            assertEquals(1, repo.delete(new SaleCriteria().withSaleId(sale.id())));
        });
    }

    // :: The reports' aggregates

    @Test
    public void theTotalsByDay_addUpToTheSales() {
        var week = new SaleCriteria()
                .withUnitId(1L)
                .withStatus(SaleStatus.PAID)
                .withAt(at -> at.between(today.minusDays(7)
                        .atStartOfDay(), today.atStartOfDay()));
        var repo = sales(Language.EN_US);
        var totals = repo.totalsByDay(week);
        assertEquals(repo.count(week), totals.stream()
                .mapToLong(t -> t.count())
                .sum());
        var paymentTotals = repo.paymentTotals(week);
        assertEquals(totals.stream()
                .mapToLong(t -> t.total())
                .sum(),
                paymentTotals.stream()
                        .mapToLong(t -> t.amount())
                        .sum());
    }

    @Test
    public void theProductTotals_andTheCategories_agree() {
        var month = new SaleCriteria()
                .withStatus(SaleStatus.PAID)
                .withAt(at -> at.between(today.minusDays(30)
                        .atStartOfDay(), today.atStartOfDay()));
        var repo = sales(Language.EN_US);
        var products = repo.productTotals(month);
        var revenue = products.stream()
                .mapToLong(p -> p.revenue())
                .sum();
        var parents = new HashMap<Long, Long>();
        CategoryRepository.BEAN.get()
                .fetch(new CategoryCriteria(), 0, 1000)
                .forEach(c -> parents.put(c.id(), c.parent() == null ? null
                        : c.parent()
                                .id()));
        var roots = CategoryRoots.of(parents);
        var categories = repo.categoryTotals(month, roots);
        assertEquals("every product is still there", revenue, categories.stream()
                .mapToLong(c -> c.revenue())
                .sum());
        for (var i = 1; i < categories.size(); i++) {
            assertTrue(categories.get(i - 1)
                    .revenue() >= categories.get(i)
                            .revenue());
        }
        var top = repo.topProductsByCategory(month, roots, 3);
        var perCategory = new HashMap<Long, Integer>();
        top.forEach(t -> perCategory.merge(t.categoryId(), 1, Integer::sum));
        assertTrue(perCategory.values()
                .stream()
                .allMatch(n -> n <= 3));
        assertEquals(categories.size(), perCategory.size());
        assertEquals(categories.get(0)
                .categoryId(),
                roots.get(new Category().withId(roots.get(categories.get(0)
                        .categoryId()))
                        .id())
                        .longValue());
    }

    // :: Cash registers

    @Test
    public void aClosedRegister_balances_withItsSalesAndMovements() {
        var projection = registers(Language.PT_BR).newProjection()
                .withMovements(PV.singletonList(new CashMovement()
                        .withKind(CashMovementKind.TOP_UP)
                        .withAmount(PV.i32)
                        .withAt(LocalDateTime.MIN)
                        .withNote(PV.str), null));
        var register = registers(Language.PT_BR).fetchById(1L, projection);
        var cashIn = sales(Language.EN_US).fetch(new SaleCriteria()
                .withCashId(1L)
                .withProjection(withLines()), 0, 1000)
                .stream()
                .mapToInt(SaleTotals::cashOf)
                .sum();
        assertEquals(ExpectedCash.of(register, cashIn) + register.difference(), register.closing()
                .intValue());
        assertTrue(register.movements()
                .stream()
                .anyMatch(m -> "Depósito no cofre".equals(m.note())));
        var open = registers(Language.EN_US).fetch(new CashRegisterCriteria().withOpen(true), 0, 10);
        assertTrue("today's are open", open.stream()
                .allMatch(r -> r.date()
                        .equals(today)));
    }

    @Test
    public void aRegistersMovements_growByPosition_andARegisterWithSales_isNotDeleted() {
        var registers = registers(Language.EN_US);
        var withSales = new CashRegisterCriteria().withCashId(1L);
        assertThrows(InvalidRequestException.class, () -> registers.delete(withSales));
        rolledBack(_ -> {
            var repo = registers(Language.IT_IT);
            var register = new CashRegister()
                    .withUnit(new Unit().withId(1L))
                    .withDate(today.plusDays(1))
                    .withOpening(20_000)
                    .withMovements(List.of(new CashMovement()
                            .withKind(CashMovementKind.TOP_UP)
                            .withAmount(5000)
                            .withAt(today.plusDays(1)
                                    .atTime(8, 30))
                            .withNoteTexts(new TranslatedText("Change fund", "Troco", "Fondo cassa"))));
            assertTrue(repo.insert(register));
            var projection = repo.newProjection()
                    .withMovements(PV.singletonList(new CashMovement()
                            .withKind(CashMovementKind.TOP_UP)
                            .withAmount(PV.i32)
                            .withAt(LocalDateTime.MIN)
                            .withNote(PV.str), null));
            var read = repo.fetchById(register.id(), projection);
            assertEquals("Fondo cassa", read.movements()
                    .get(0)
                    .note());
            var withdrawn = repo.fetchById(register.id(), projection)
                    .withMovements(List.of(read.movements()
                            .get(0),
                            new CashMovement()
                                    .withKind(CashMovementKind.WITHDRAWAL)
                                    .withAmount(10_000)
                                    .withAt(today.plusDays(1)
                                            .atTime(12, 0))
                                    .withNote("Versamento")));
            assertTrue(repo.update(withdrawn, read, projection));
            assertEquals("a new one fills the default too", "Versamento",
                    registers(Language.EN_US).fetchById(register.id(),
                            projection)
                            .movements()
                            .get(1)
                            .note());
            assertEquals(1, repo.delete(new CashRegisterCriteria().withCashId(register.id())));
        });
    }

    /**
     * A moment is written as its {@code TIMESTAMP(0)} column keeps it, cut and never rounded into the next day
     * (framework ADRs 0148, 0149): a sale's, inserted through {@code NewColumns}, and a cash movement's, a child row
     * the repository writes by hand.
     */
    @Test
    public void aMomentWritten_isCutAtTheSecond_neverRoundedIntoTheNextDay() {
        var late = today.atTime(23, 59, 59, 700_000_000);
        var kept = today.atTime(23, 59, 59);
        rolledBack(_ -> {
            var repo = sales(Language.EN_US);
            var sale = new Sale()
                    .withUnit(new Unit().withId(1L))
                    .withSeller(new User().withId(3L))
                    .withStatus(SaleStatus.DRAFT)
                    .withItems(List.of())
                    .withPayments(List.of())
                    .withTotal(0)
                    .withAt(late);
            assertTrue(repo.insert(sale));
            assertEquals(kept, repo.fetchById(sale.id(), new Sale().withAt(LocalDateTime.MIN))
                    .at());

            var registers = registers(Language.EN_US);
            var register = new CashRegister()
                    .withUnit(new Unit().withId(1L))
                    .withDate(today.plusDays(1))
                    .withOpening(0)
                    .withMovements(List.of(new CashMovement()
                            .withKind(CashMovementKind.TOP_UP)
                            .withAmount(100)
                            .withAt(late)
                            .withNote("")));
            assertTrue(registers.insert(register));
            var projection = registers.newProjection()
                    .withMovements(PV.singletonList(new CashMovement().withAt(LocalDateTime.MIN), null));
            assertEquals(kept, registers.fetchById(register.id(), projection)
                    .movements()
                    .get(0)
                    .at());
        });
    }

    // :: The customer's situation

    @Test
    public void aPaidSale_keepsALongRegisteredCustomerActive() {
        rolledBack(_ -> {
            var customers = CustomerRepository.BEAN.get()
                    .with(in(Language.EN_US));
            var customer = new Customer()
                    .withName("Comprador")
                    .withCpf("52998224725")
                    .withEmail("comprador@petmail.example")
                    .withCep("01310100")
                    .withAddress("Avenida Paulista, 1 — Bela Vista")
                    .withMarketing(false)
                    .withBalance(0)
                    .withCreatedAt(today.minusDays(400)
                            .atTime(9, 0))
                    .withUnit(new Unit().withId(1L))
                    .withPhones(List.of());
            customers.insert(customer);
            var projection = customers.newProjection()
                    .withSituation(CustomerSituation.ACTIVE);
            assertEquals(CustomerSituation.INACTIVE, customers.fetchById(customer.id(), projection)
                    .situation());
            var sale = new Sale()
                    .withUnit(new Unit().withId(1L))
                    .withSeller(new User().withId(3L))
                    .withCustomer(customer)
                    .withStatus(SaleStatus.CANCELLED)
                    .withItems(List.of())
                    .withPayments(List.of())
                    .withTotal(0)
                    .withAt(today.minusDays(5)
                            .atTime(10, 0));
            sales(Language.EN_US).insert(sale);
            assertEquals("a cancelled one does not count", CustomerSituation.INACTIVE, customers.fetchById(customer
                    .id(), projection)
                    .situation());
            sales(Language.EN_US).update(new Sale()
                    .withId(sale.id())
                    .withStatus(SaleStatus.PAID),
                    new Sale()
                            .withId(sale.id())
                            .withStatus(SaleStatus.CANCELLED),
                    new Sale().withStatus(SaleStatus.DRAFT));
            assertEquals(CustomerSituation.ACTIVE, customers.fetchById(customer.id(), projection)
                    .situation());
            assertTrue(customers.count(new CustomerCriteria().withSituation(CustomerSituation.DEBTOR)) > 0);
        });
    }
}
