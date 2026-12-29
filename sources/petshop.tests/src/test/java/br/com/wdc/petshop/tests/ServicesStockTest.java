package br.com.wdc.petshop.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.List;

import br.com.wdc.framework.commons.lang.SortTerm;
import br.com.wdc.framework.commons.lang.Words;
import br.com.wdc.petshop.api.catalog.CatalogStructs.StockStatus;
import br.com.wdc.petshop.api.pet.PetStructs.AnimalSize;
import br.com.wdc.petshop.api.service.ServiceStructs.ServiceCategory;
import br.com.wdc.petshop.api.stock.StockStructs.StockGrouping;
import br.com.wdc.petshop.api.stock.StockStructs.StockMovementKind;
import br.com.wdc.petshop.api.stock.StockStructs.StockSort;
import br.com.wdc.petshop.presentation.component.productpicker.ProductPickerScope;
import br.com.wdc.petshop.presentation.presenter.account.signin.SignInScope;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedScope;
import br.com.wdc.petshop.presentation.presenter.restricted.services.ServicesKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.services.ServicesScope;
import br.com.wdc.petshop.presentation.presenter.restricted.services.newservice.ServiceNewKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.services.newservice.ServiceNewScope;
import br.com.wdc.petshop.presentation.presenter.restricted.stock.StockKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.stock.StockPresenter;
import br.com.wdc.petshop.presentation.presenter.restricted.stock.StockScope;
import br.com.wdc.petshop.presentation.presenter.restricted.stock.count.StockCountKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.stock.count.StockCountPresenter;
import br.com.wdc.petshop.presentation.presenter.restricted.stock.count.StockCountScope;
import br.com.wdc.petshop.presentation.presenter.restricted.stock.movement.StockMovementKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.stock.movement.StockMovementScope;
import org.junit.After;
import org.junit.AfterClass;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

/** The services' and the stock's sections, on a test host over a server of their own. */
public class ServicesStockTest {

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

    @Before
    public void start() {
        this.app = new PetshopTestApplication();
    }

    @After
    public void stop() {
        this.app.release();
    }

    // :: Services

    @Test
    public void thePriceTable_editedCellByCell_adjustedAndSaved() {
        signIn("ana");
        this.app.flip("services");
        assertSame(ServicesKeys.PLACE, this.app.lastPlace());
        var table = services();
        assertEquals("every category, then each one", 8, table.tabs.get()
                .size());
        var all = table.rows.get()
                .size();
        assertEquals(all, table.tabs.get()
                .get(0).count.intValue());

        table.onCategory.run(ServiceCategory.BATH);
        assertEquals("services?sv-category=bath", address());
        assertTrue(table.rows.get()
                .stream()
                .allMatch(row -> row.category == ServiceCategory.BATH));
        var row = table.rows.get()
                .get(0);

        table.onEditCell.run(row.id, "minutes", "3");
        assertNotNull("out of range", table.notice.get());
        assertEquals(0, table.pendingCount.get()
                .intValue());
        table.onEditCell.run(row.id, "S", "123.40"); // as the cell sends it
        table.onEditCell.run(row.id, "minutes", String.valueOf(row.minutes + 5));
        var edited = table.rows.get()
                .get(0);
        assertEquals(12340, edited.prices.get(0)
                .intValue());
        assertEquals(List.of("minutes", "S"), edited.changed);
        assertEquals(2, table.pendingCount.get()
                .intValue());
        assertEquals(1, table.pendingServices.get()
                .intValue());

        table.onCategory.run(null);
        assertEquals("services", address());
        assertEquals("the changes stay across the tabs", 2, table.pendingCount.get()
                .intValue());
        table.onCategory.run(ServiceCategory.BATH);

        table.adjust.input("x");
        table.onAdjust.run();
        assertNotNull(table.notice.get());
        table.adjust.input("10");
        table.onAdjust.run();
        assertTrue(table.pendingServices.get() >= table.rows.get()
                .size());
        assertTrue("to R$ 0.10", table.rows.get()
                .stream()
                .allMatch(each -> each.prices.stream()
                        .allMatch(cents -> cents % 10 == 0)));
        table.onDiscard.run();
        assertEquals(0, table.pendingCount.get()
                .intValue());
        assertEquals(row, table.rows.get()
                .get(0));

        table.onEditCell.run(row.id, "XL", "999.90");
        table.onEditCell.run(row.id, "minutes", String.valueOf(row.minutes + 5));
        table.onSave.run();
        assertEquals(0, table.pendingCount.get()
                .intValue());
        var saved = table.rows.get()
                .stream()
                .filter(each -> each.id.equals(row.id))
                .findFirst()
                .orElseThrow();
        assertEquals(99990, saved.prices.get(3)
                .intValue());
        assertEquals(row.minutes + 5, saved.minutes.intValue());
        assertEquals(List.of(), saved.changed);
    }

    @Test
    public void aNewService_inADialog_overThePriceTable() {
        signIn("ana");
        this.app.flip("services");
        var table = services();
        var before = table.tabs.get()
                .get(0).count;
        table.onNew.run();
        assertSame(ServiceNewKeys.PLACE, this.app.lastPlace());
        assertEquals("services-new", address());
        var form = newService();
        assertEquals(7, form.categories.get()
                .size());

        form.onSave.run();
        assertNotNull(form.name.error.get());
        assertNotNull(form.categoryError.get());
        assertEquals(List.of(AnimalSize.S, AnimalSize.M, AnimalSize.L, AnimalSize.XL), form.priceErrors.get());
        form.name.input("Banho de ofurô");
        form.onCategory.run(ServiceCategory.BATH);
        form.minutes.input("4");
        assertNotNull(form.minutes.error.get());
        form.minutes.input("50");
        assertNull(form.minutes.error.get());
        for (var size : AnimalSize.values()) {
            form.onSyncPrice.run(size, "80,00");
        }
        form.onSave.run();

        assertNull(this.app.getRootScope().modal.get());
        assertEquals("services", address());
        assertEquals("the table was told", before + 1, services().tabs.get()
                .get(0).count.intValue());
        assertTrue(services().rows.get()
                .stream()
                .anyMatch(row -> row.name.equals("Banho de ofurô") && row.minutes == 50));
    }

    // :: Stock

    @Test
    public void theStock_aPageOnTheServer_filteredGroupedAndSorted() {
        signIn("ana");
        this.app.flip("stock");
        assertSame(StockKeys.PLACE, this.app.lastPlace());
        var stock = stock();
        assertEquals(StockPresenter.PAGE_SIZE, stock.rows.get()
                .size());
        assertEquals(stock.productCount.get(), stock.total.get());
        assertTrue(stock.productCount.get() > 1000);
        assertTrue(stock.alertCount.get() >= stock.zeroCount.get());
        assertFalse(stock.unitName.get()
                .isEmpty());

        stock.onAlerts.run(1);
        assertEquals("stock?es-alerts=1", address());
        assertEquals(stock.alertCount.get(), stock.total.get());
        assertTrue(stock.rows.get()
                .stream()
                .noneMatch(row -> row.status == StockStatus.OK));
        stock.onAlerts.run(0);

        stock.onSort.run(List.of(SortTerm.desc(StockSort.VALUE)));
        assertEquals("stock?es-sort=value%3Adesc", address());
        var rows = stock.rows.get();
        assertTrue(rows.get(0).value >= rows.get(1).value);
        assertEquals(rows.stream()
                .mapToInt(row -> row.value)
                .max()
                .orElseThrow(), rows.get(0).value.intValue());

        stock.onGroup.run(StockGrouping.CATEGORY);
        var groups = stock.groups.get();
        assertFalse(groups.isEmpty());
        assertEquals(groups.get(0).name, stock.rows.get()
                .get(0).group);
        assertTrue("a group's sums are over all its rows", groups.get(0).count >= stock.rows.get()
                .stream()
                .filter(row -> row.group.equals(groups.get(0).name))
                .count());

        stock.onPage.run(100_000);
        var last = stock.page.get();
        assertEquals((stock.total.get() + StockPresenter.PAGE_SIZE - 1) / StockPresenter.PAGE_SIZE, last.intValue());
        assertTrue(address().contains("es-page=" + last));

        var sku = stock.rows.get()
                .get(0).sku;
        stock.onSearch.run(" " + sku + " ");
        assertEquals(1, stock.page.get()
                .intValue());
        assertEquals(1, stock.total.get()
                .intValue());
        assertEquals(sku, stock.rows.get()
                .get(0).sku);

        // the words of the search folded as the database folds them: no accents, no case, a word's start
        stock.onSearch.run("");
        var name = stock.rows.get()
                .get(0).productName;
        var asked = Words.fold(name)
                .toUpperCase(java.util.Locale.ROOT);
        var firstWord = Words.split(name)
                .get(0);
        stock.onSearch.run(firstWord.substring(0, Math.min(3, firstWord.length())) + " " + asked.substring(asked
                .lastIndexOf(' ') + 1));
        assertTrue(stock.rows.get()
                .stream()
                .anyMatch(row -> row.productName.equals(name)));
    }

    @Test
    public void aMovement_inADialog_movesTheStock_andTellsTheList() {
        signIn("ana");
        this.app.flip("stock");
        var stock = stock();
        var row = stock.rows.get()
                .stream()
                .filter(each -> each.quantity > 0)
                .findFirst()
                .orElseThrow();

        stock.onMove.run(row.productId, StockMovementKind.OUT);
        assertSame(StockMovementKeys.PLACE, this.app.lastPlace());
        assertEquals("stock-movement?em-product=" + row.productId + "&em-kind=out", address());
        var dialog = movement();
        assertEquals(row.productName, dialog.productName.get());
        assertEquals(row.quantity, dialog.current.get());
        assertFalse(dialog.canSave.get());

        dialog.quantity.input(String.valueOf(row.quantity + 1));
        assertNotNull("not enough", dialog.quantity.error.get());
        assertFalse(dialog.canSave.get());
        dialog.quantity.input("-1");
        assertNotNull("an outflow is positive", dialog.quantity.error.get());
        dialog.onKind.run(StockMovementKind.ADJUSTMENT);
        assertEquals("stock-movement?em-product=" + row.productId + "&em-kind=adjustment", address());
        assertNull(dialog.quantity.error.get());
        assertEquals(row.quantity - 1, dialog.after.get()
                .intValue());
        dialog.onSave.run();

        assertNull(this.app.getRootScope().modal.get());
        assertEquals("stock", address());
        assertEquals("the list was told", row.quantity - 1, stock().rows.get()
                .stream()
                .filter(each -> each.productId.equals(row.productId))
                .findFirst()
                .orElseThrow().quantity.intValue());

        stock().onNewMovement.run();
        assertEquals("stock-movement", address());
        var picking = movement();
        assertNull(picking.product.get());
        assertFalse(picking.canSave.get());
        var picker = (ProductPickerScope) picking.picker.get();
        picker.onSearch.run(row.sku);
        picker.onPick.run(picker.options.get()
                .get(0).id);
        assertEquals("stock-movement?em-product=" + row.productId, address());
        assertEquals(row.quantity - 1, picking.current.get()
                .intValue());
        assertEquals(StockMovementKind.ADJUSTMENT, picking.recent.get()
                .get(0).kind);
        picking.onClose.run();
        assertEquals("stock", address());

        this.app.flip("stock-movement?em-product=999999");
        assertNotNull(movement().failure.get());
        assertNull(movement().product.get());
        assertEquals("the unknown product left the address", "stock-movement", address());
    }

    @Test
    public void anInventoryCount_ofACategory_adjustsWhatDiffers() {
        signIn("ana");
        this.app.flip("stock");
        stock().onCount.run();
        assertSame(StockCountKeys.PLACE, this.app.lastPlace());
        var count = count();
        assertFalse(count.categories.get()
                .isEmpty());
        assertTrue(count.rows.get()
                .isEmpty());
        var category = count.categories.get()
                .stream()
                .filter(choice -> choice.count < 200)
                .findFirst()
                .orElseThrow();
        count.onCategory.run(category.id);
        assertEquals("stock-count?ei-category=" + category.id, address());
        var rows = count.rows.get();
        assertFalse(rows.isEmpty());
        var first = rows.get(0);
        var second = rows.get(1);

        count.onCount.run(first.productId, String.valueOf(first.expected + 2));
        count.onCount.run(second.productId, String.valueOf(second.expected));
        assertEquals(2, count.countedCount.get()
                .intValue());
        assertEquals(1, count.divergentCount.get()
                .intValue());
        assertEquals(2, count.balance.get()
                .intValue());
        assertTrue(count.canApply.get());
        count.onCount.run(second.productId, "");
        assertEquals(1, count.countedCount.get()
                .intValue());

        // a page at a time: what was counted stays across the pages
        assertTrue(count.total.get() > StockCountPresenter.PAGE_SIZE);
        assertEquals(StockCountPresenter.PAGE_SIZE, rows.size());
        count.onPage.run(2);
        assertEquals(2, count.page.get()
                .intValue());
        assertTrue(count.rows.get()
                .stream()
                .noneMatch(row -> row.productId.equals(first.productId)));
        assertEquals(1, count.countedCount.get()
                .intValue());
        assertEquals(2, count.balance.get()
                .intValue());
        count.onPage.run(1);
        assertEquals(first.expected + 2, count.rows.get()
                .get(0).counted.intValue());

        // the rest counted as their stock: on every page, none diverging
        count.onFillExpected.run();
        assertEquals(count.total.get(), count.countedCount.get());
        assertEquals(1, count.divergentCount.get()
                .intValue());
        assertEquals(second.expected, count.rows.get()
                .get(1).counted);
        assertEquals(1, count.divergentCount.get()
                .intValue());

        count.onApply.run();
        assertNotNull(count.notice.get());
        assertEquals("read again: nothing counted", 0, count.countedCount.get()
                .intValue());
        assertEquals(first.expected + 2, count.rows.get()
                .stream()
                .filter(row -> row.productId.equals(first.productId))
                .findFirst()
                .orElseThrow().expected.intValue());

        count.onClose.run();
        assertNull(this.app.getRootScope().modal.get());
        assertEquals("stock", address());
    }

    // :: Helpers

    private void signIn(String login) {
        this.app.host.startAt("");
        var signIn = (SignInScope) this.app.content();
        signIn.onSignIn.run(login, "petshop");
        assertEquals("signed in: " + signIn.error.message(), 0, signIn.error.code());
    }

    private String address() {
        return this.app.host.history()
                .current();
    }

    private RestrictedScope shell() {
        return (RestrictedScope) this.app.content();
    }

    private ServicesScope services() {
        return (ServicesScope) shell().content.get();
    }

    private ServiceNewScope newService() {
        return (ServiceNewScope) this.app.getRootScope().modal.get();
    }

    private StockScope stock() {
        return (StockScope) shell().content.get();
    }

    private StockMovementScope movement() {
        return (StockMovementScope) this.app.getRootScope().modal.get();
    }

    private StockCountScope count() {
        return (StockCountScope) this.app.getRootScope().modal.get();
    }
}
