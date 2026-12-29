package br.com.wdc.petshop.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import br.com.wdc.framework.api.ActionRunner;
import br.com.wdc.framework.api.Api;
import br.com.wdc.framework.api.ApiError;
import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.commons.lang.SortTerm;
import br.com.wdc.petshop.api.catalog.CatalogStructs;
import br.com.wdc.petshop.api.catalog.CatalogStructs.ProductLevel;
import br.com.wdc.petshop.api.catalog.CatalogStructs.StockStatus;
import br.com.wdc.petshop.api.catalog.CategoryQuery;
import br.com.wdc.petshop.api.catalog.ProductGet;
import br.com.wdc.petshop.api.pet.PetStructs.AnimalSize;
import br.com.wdc.petshop.api.service.ServiceCategoryQuery;
import br.com.wdc.petshop.api.service.ServiceCreate;
import br.com.wdc.petshop.api.service.ServicePriceUpdate;
import br.com.wdc.petshop.api.service.ServicePriceUpdate.PriceTable;
import br.com.wdc.petshop.api.service.ServiceQuery;
import br.com.wdc.petshop.api.service.ServiceStructs;
import br.com.wdc.petshop.api.service.ServiceStructs.ServiceCategory;
import br.com.wdc.petshop.api.service.ServiceStructs.ServiceFields;
import br.com.wdc.petshop.api.service.ServiceStructs.ServicePrices;
import br.com.wdc.petshop.api.service.ServiceStructs.ServiceRow;
import br.com.wdc.petshop.api.service.ServiceStructs.SizePrice;
import br.com.wdc.petshop.api.service.ServiceUpdate;
import br.com.wdc.petshop.api.stock.InventoryCreate;
import br.com.wdc.petshop.api.stock.InventoryCreate.Count;
import br.com.wdc.petshop.api.stock.InventoryCreate.Inventory;
import br.com.wdc.petshop.api.stock.StockLevelUpdate;
import br.com.wdc.petshop.api.stock.StockLevelUpdate.LevelChanges;
import br.com.wdc.petshop.api.stock.StockMovementCreate;
import br.com.wdc.petshop.api.stock.StockMovementCreate.NewMovement;
import br.com.wdc.petshop.api.stock.StockMovementQuery;
import br.com.wdc.petshop.api.stock.StockQuery;
import br.com.wdc.petshop.api.stock.StockStructs.StockGrouping;
import br.com.wdc.petshop.api.stock.StockStructs.StockSort;
import br.com.wdc.petshop.api.stock.StockStructs;
import br.com.wdc.petshop.api.stock.StockStructs.MovementRow;
import br.com.wdc.petshop.api.stock.StockStructs.StockMovementKind;
import br.com.wdc.petshop.api.stock.StockStructs.StockRow;
import br.com.wdc.petshop.presentation.presenter.account.signin.SignInScope;
import org.junit.After;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

/** The services' catalog and the stock's actions (subjects {@code service}, {@code stock} and {@code catalog}). */
public class ServiceStockActionsTest {

    /** Elisa, the cashier, works at unit 3 alone. */
    static final long UNIT = 3L;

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

    private static List<SizePrice> prices(int s, int m, int l, int xl) {
        return List.of(new SizePrice(AnimalSize.S, s), new SizePrice(AnimalSize.M, m), new SizePrice(AnimalSize.L, l),
                new SizePrice(AnimalSize.XL, xl));
    }

    // :: Services

    @Test
    public void theServicesCategories_inTheirOrder() {
        var categories = as("bruno").run(new ServiceCategoryQuery())
                .categories();
        assertEquals(
                List.of(ServiceCategory.BATH, ServiceCategory.GROOMING, ServiceCategory.BATH_GROOMING,
                        ServiceCategory.BEAUTY_CARE, ServiceCategory.CONSULTATION, ServiceCategory.VACCINATION,
                        ServiceCategory.BOARDING),
                categories.stream()
                        .map(ServiceStructs.CategoryRow::id)
                        .toList());
        assertTrue(categories.stream()
                .allMatch(category -> category.color()
                        .matches("#[0-9a-fA-F]{6}")));
    }

    @Test
    public void theServices_inTheOrderTheyWereRegistered() {
        var ids = as("bruno").run(new ServiceQuery())
                .services()
                .stream()
                .map(ServiceRow::id)
                .toList();
        assertFalse(ids.isEmpty());
        assertEquals("as the TypeScript pet shop lists them: the POS's shortcuts and an appointment's services follow",
                ids.stream()
                        .sorted()
                        .toList(),
                ids);
    }

    @Test
    public void aService_registeredChangedAndPriced_byAManager() {
        var manager = as("ana");
        var fields = new ServiceFields(ServiceCategory.BATH, "Banho de teste", 45, prices(5000, 6000, 7000, 8000),
                null);
        var created = manager.run(new ServiceCreate().withFields(fields))
                .service();
        assertEquals("Banho de teste", created.name());
        var bath = manager.run(new ServiceCategoryQuery())
                .categories()
                .get(0);
        assertEquals("no color: its category's", bath.color(), created.color());
        assertTrue(manager.run(new ServiceQuery().withCategory(ServiceCategory.BATH))
                .services()
                .stream()
                .allMatch(service -> service.category() == ServiceCategory.BATH));
        assertTrue(manager.run(new ServiceQuery().withCategory(ServiceCategory.BATH))
                .services()
                .stream()
                .anyMatch(service -> service.id()
                        .equals(created.id())));

        var changed = manager.run(new ServiceUpdate()
                .withServiceId(created.id())
                .withFields(new ServiceFields(ServiceCategory.GROOMING, "Tosa de teste", 60, prices(1, 2, 3, 4),
                        "#123abc")))
                .service();
        assertEquals(ServiceCategory.GROOMING, changed.category());
        assertEquals(60, changed.minutes()
                .intValue());
        assertEquals("#123abc", changed.color());

        var saved = manager.run(new ServicePriceUpdate().withTable(new PriceTable(List.of(new ServicePrices(created
                .id(), prices(100, 200, 300, 400), null)))))
                .services();
        assertEquals(prices(100, 200, 300, 400), saved.get(0)
                .prices());
        assertEquals("no minutes given: the same", 60, saved.get(0)
                .minutes()
                .intValue());
        // the table saves the minutes too, when a line gives them
        var timed = manager.run(new ServicePriceUpdate().withTable(new PriceTable(List.of(new ServicePrices(created
                .id(), prices(100, 200, 300, 400), 75)))))
                .services();
        assertEquals(75, timed.get(0)
                .minutes()
                .intValue());
        assertFails(ServiceStructs.Error.INVALID_MINUTES, () -> manager.run(new ServicePriceUpdate().withTable(
                new PriceTable(List.of(new ServicePrices(created.id(), prices(100, 200, 300, 400), 4))))));

        assertFails(ServiceStructs.Error.INVALID_NAME, () -> manager.run(new ServiceCreate().withFields(
                new ServiceFields(ServiceCategory.BATH, " ", 45, prices(1, 2, 3, 4), null))));
        assertFails(ServiceStructs.Error.INVALID_MINUTES, () -> manager.run(new ServiceCreate().withFields(
                new ServiceFields(ServiceCategory.BATH, "X", 4, prices(1, 2, 3, 4), null))));
        assertFails(ServiceStructs.Error.INVALID_CATEGORY, () -> manager.run(new ServiceCreate().withFields(
                new ServiceFields(null, "X", 45, prices(1, 2, 3, 4), null))));
        assertFails(ServiceStructs.Error.INVALID_PRICES, () -> manager.run(new ServiceCreate().withFields(
                new ServiceFields(ServiceCategory.BATH, "X", 45, prices(1, 2, 3, 10_000_001), null))));
        assertFails(ServiceStructs.Error.INVALID_PRICES, () -> manager.run(new ServiceCreate().withFields(
                new ServiceFields(ServiceCategory.BATH, "X", 45, List.of(new SizePrice(AnimalSize.S, 1)), null))));
        assertFails(ServiceStructs.Error.INVALID_COLOR, () -> manager.run(new ServiceCreate().withFields(
                new ServiceFields(ServiceCategory.BATH, "X", 45, prices(1, 2, 3, 4), "red"))));
        assertFails(ServiceStructs.Error.SERVICE_NOT_FOUND, () -> manager.run(new ServicePriceUpdate().withTable(
                new PriceTable(List.of(new ServicePrices(created.id(), prices(9, 9, 9, 9), null), new ServicePrices(
                        999_999L, prices(1, 2, 3, 4), null))))));
        assertEquals("nothing written when one fails", prices(100, 200, 300, 400), manager.run(new ServiceQuery()
                .withCategory(ServiceCategory.GROOMING))
                .services()
                .stream()
                .filter(service -> service.id()
                        .equals(created.id()))
                .findFirst()
                .orElseThrow()
                .prices());

        var cashier = as("elisa");
        assertFails(Api.Error.FORBIDDEN, () -> cashier.run(new ServiceCreate().withFields(fields)));
    }

    // :: Stock

    @Test
    public void aUnitsStock_byName_itsAlertsAndCategories() {
        var actions = as("elisa");
        var all = actions.run(new StockQuery())
                .page();
        var rows = all.items();
        assertEquals(StockQuery.DEFAULT_SIZE, rows.size());
        assertEquals(0, (int) all.page());
        assertEquals("every row listed: the unit's", all.unit(), all.listed());
        assertEquals((all.listed()
                .count() + StockQuery.DEFAULT_SIZE - 1) / StockQuery.DEFAULT_SIZE, (int) all.totalPages());
        assertTrue("the user's first unit", rows.stream()
                .allMatch(row -> row.unitId() == UNIT));
        assertTrue(rows.stream()
                .allMatch(row -> row.value() == Math.max(0, row.quantity()) * row.cost()));
        var alerts = actions.run(new StockQuery().withAlert(true))
                .page();
        assertTrue(alerts.items()
                .stream()
                .noneMatch(row -> row.status() == StockStatus.OK));
        assertEquals(all.unit()
                .alerts(),
                alerts.listed()
                        .count());
        assertEquals(all.unit(), alerts.unit());
        assertFails(StockStructs.Error.UNIT_NOT_YOURS, () -> actions.run(new StockQuery().withUnitId(1L)));

        var categories = actions.run(new CategoryQuery())
                .categories();
        var root = categories.stream()
                .filter(category -> category.parentId() == null && category.productCount() > 0)
                .findFirst()
                .orElseThrow();
        var ofRoot = actions.run(new StockQuery().withCategoryId(root.id()))
                .page();
        assertFalse(ofRoot.items()
                .isEmpty());
        assertTrue(ofRoot.listed()
                .count() < all.listed()
                        .count());
        var children = categories.stream()
                .filter(category -> root.id()
                        .equals(category.parentId()))
                .mapToInt(CatalogStructs.CategoryRow::productCount)
                .sum();
        assertTrue("a root counts its descendants' products", root.productCount() >= children);
    }

    @Test
    public void aUnitsStock_itsSumsGroupsSearchOrderAndPages() {
        var actions = as("elisa");
        var leaf = actions.run(new CategoryQuery())
                .categories()
                .stream()
                .filter(category -> category.productCount() > 0 && category.productCount() <= StockQuery.MAX_SIZE)
                .findFirst()
                .orElseThrow();
        // the sums are the rows' own
        var ofLeaf = actions.run(new StockQuery()
                .withCategoryId(leaf.id())
                .withSize(StockQuery.MAX_SIZE))
                .page();
        var items = ofLeaf.items();
        assertEquals((int) ofLeaf.listed()
                .count(), items.size());
        assertEquals(items.stream()
                .mapToLong(StockRow::quantity)
                .sum(),
                (long) ofLeaf.listed()
                        .quantity());
        assertEquals(items.stream()
                .mapToLong(row -> Math.max(0, row.minimum() - row.quantity()))
                .sum(),
                (long) ofLeaf.listed()
                        .shortage());
        assertEquals(items.stream()
                .mapToLong(StockRow::value)
                .sum(),
                (long) ofLeaf.listed()
                        .value());
        assertEquals(items.stream()
                .filter(row -> row.status() != StockStatus.OK)
                .count(),
                (long) ofLeaf.listed()
                        .alerts());

        // grouped: the groups first in the order, each with the sums of all its rows
        var grouped = actions.run(new StockQuery().withGroup(StockGrouping.SUPPLIER))
                .page();
        var names = grouped.items()
                .stream()
                .map(StockRow::supplierName)
                .distinct()
                .toList();
        assertEquals(names, grouped.groups()
                .stream()
                .map(StockQuery.StockGroup::name)
                .toList());
        var first = grouped.groups()
                .get(0);
        assertTrue("a group's sums go past the page", first.sums()
                .count() >= grouped.items()
                        .stream()
                        .filter(row -> row.supplierName()
                                .equals(first.name()))
                        .count());
        assertTrue(actions.run(new StockQuery())
                .page()
                .groups()
                .isEmpty());

        // the search: each word starts a word of the SKU or a name
        var sample = items.get(0);
        var found = actions.run(new StockQuery().withSearch(sample.sku()))
                .page();
        assertTrue(found.items()
                .stream()
                .anyMatch(row -> row.productId()
                        .equals(sample.productId())));
        assertTrue(found.listed()
                .count() < grouped.listed()
                        .count());

        // the order asked, and a page past the last brought to the last
        var byValue = actions.run(new StockQuery().withSort(List.of(SortTerm.desc(StockSort.VALUE))))
                .page()
                .items();
        for (var i = 1; i < byValue.size(); i++) {
            assertTrue(byValue.get(i - 1)
                    .value() >= byValue.get(i)
                            .value());
        }
        var last = actions.run(new StockQuery().withPage(999_999))
                .page();
        assertEquals(last.totalPages() - 1, (int) last.page());
        assertFalse(last.items()
                .isEmpty());
    }

    @Test
    public void aProduct_withItsStockAtEachUnit() {
        var actions = as("elisa");
        var row = actions.run(new StockQuery())
                .page()
                .items()
                .get(0);
        var product = actions.run(new ProductGet().withProductId(row.productId()))
                .product();
        assertEquals(row.sku(), product.sku());
        assertEquals(row.categoryName(), product.categoryPath()
                .get(product.categoryPath()
                        .size() - 1));
        assertTrue(product.levels()
                .stream()
                .anyMatch(level -> level.unitId() == UNIT && level.quantity()
                        .equals(row.quantity())));
        assertEquals(product.levels()
                .stream()
                .mapToInt(ProductLevel::quantity)
                .sum(),
                product.stock()
                        .intValue());
        assertFails(CatalogStructs.Error.PRODUCT_NOT_FOUND, () -> actions.run(new ProductGet().withProductId(
                999_999L)));
    }

    @Test
    public void theStock_movedCountedAndItsLevelChanged() {
        var cashier = as("elisa");
        StockRow row = cashier.run(new StockQuery())
                .page()
                .items()
                .stream()
                .filter(each -> each.quantity() >= 2)
                .findFirst()
                .orElseThrow();
        var id = row.productId();
        var in = cashier.run(new StockMovementCreate().withMovement(new NewMovement(UNIT, id, StockMovementKind.IN, 5)))
                .level();
        assertEquals(row.quantity() + 5, in.quantity()
                .intValue());
        var out = cashier
                .run(new StockMovementCreate().withMovement(new NewMovement(UNIT, id, StockMovementKind.OUT, 2)))
                .level();
        assertEquals(row.quantity() + 3, out.quantity()
                .intValue());
        var adjusted = cashier
                .run(new StockMovementCreate().withMovement(new NewMovement(UNIT, id, StockMovementKind.ADJUSTMENT,
                        -3)))
                .level();
        assertEquals(row.quantity(), adjusted.quantity());
        var last = cashier.run(new StockMovementQuery().withProductId(id))
                .movements();
        // the same second: by key
        assertEquals(Set.of(StockMovementKind.ADJUSTMENT, StockMovementKind.OUT, StockMovementKind.IN),
                last.subList(0, 3)
                        .stream()
                        .map(MovementRow::kind)
                        .collect(Collectors.toSet()));
        assertTrue(last.subList(0, 3)
                .stream()
                .anyMatch(movement -> movement.quantity() == -2));
        assertFails(StockStructs.Error.SHORT, () -> cashier.run(new StockMovementCreate().withMovement(
                new NewMovement(UNIT, id, StockMovementKind.OUT, row.quantity() + 1))));
        assertFails(StockStructs.Error.QUANTITY_ZERO, () -> cashier.run(new StockMovementCreate().withMovement(
                new NewMovement(UNIT, id, StockMovementKind.IN, 0))));
        assertFails(StockStructs.Error.INVALID_QUANTITY, () -> cashier.run(new StockMovementCreate().withMovement(
                new NewMovement(UNIT, id, StockMovementKind.OUT, -1))));
        assertFails(StockStructs.Error.UNIT_NOT_YOURS, () -> cashier.run(new StockMovementCreate().withMovement(
                new NewMovement(1L, id, StockMovementKind.IN, 1))));
        assertFails(StockStructs.Error.PRODUCT_NOT_FOUND, () -> cashier.run(new StockMovementCreate().withMovement(
                new NewMovement(UNIT, 999_999L, StockMovementKind.IN, 1))));
        assertFails(Api.Error.FORBIDDEN, () -> cashier.run(new InventoryCreate().withInventory(new Inventory(UNIT,
                List.of()))));

        var manager = as("ana");
        var counted = manager.run(new InventoryCreate().withInventory(new Inventory(UNIT, List.of(new Count(id, row
                .quantity() + 1)))))
                .result();
        assertEquals(1, counted.adjusted()
                .intValue());
        assertEquals("a count equal to the stock adjusts nothing", 0, manager.run(new InventoryCreate()
                .withInventory(new Inventory(UNIT, List.of(new Count(id, row.quantity() + 1)))))
                .result()
                .adjusted()
                .intValue());

        var level = manager.run(new StockLevelUpdate()
                .withProductId(id)
                .withUnitId(UNIT)
                .withChanges(new LevelChanges(7, "L-TESTE", "2027-03-01")))
                .level();
        assertEquals(7, level.minimum()
                .intValue());
        assertEquals("L-TESTE", level.batch());
        assertEquals("2027-03-01", level.expires());
        var cleared = manager.run(new StockLevelUpdate()
                .withProductId(id)
                .withUnitId(UNIT)
                .withChanges(new LevelChanges(0, "", null)))
                .level();
        assertNull(cleared.expires());
        assertEquals("", cleared.batch());
        assertFails(StockStructs.Error.INVALID_LEVEL, () -> manager.run(new StockLevelUpdate()
                .withProductId(id)
                .withUnitId(UNIT)
                .withChanges(new LevelChanges(-1, "", null))));
        assertFails(StockStructs.Error.INVALID_LEVEL, () -> manager.run(new StockLevelUpdate()
                .withProductId(id)
                .withUnitId(UNIT)
                .withChanges(new LevelChanges(1, "x".repeat(21), null))));
    }
}
