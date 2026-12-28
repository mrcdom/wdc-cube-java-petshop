package br.com.wdc.petshop.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.List;

import br.com.wdc.framework.commons.lang.SortTerm;
import br.com.wdc.framework.cube.ChosenFile;
import br.com.wdc.framework.cube.ConfirmScope;
import br.com.wdc.petshop.api.catalog.CatalogStructs.ProductSort;
import br.com.wdc.petshop.api.catalog.CatalogStructs.StockFilter;
import br.com.wdc.petshop.api.catalog.CatalogStructs.StockStatus;
import br.com.wdc.petshop.api.catalog.ProductSuggest.SuggestionKind;
import br.com.wdc.petshop.api.impl.Pace;
import br.com.wdc.petshop.presentation.presenter.account.signin.SignInScope;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedScope;
import br.com.wdc.petshop.presentation.presenter.restricted.products.categories.GraphExtent;
import br.com.wdc.petshop.presentation.presenter.restricted.products.categories.ProductCategoriesKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.products.categories.ProductCategoriesScope;
import br.com.wdc.petshop.presentation.presenter.restricted.products.categories.ProductCategoriesScope.LinkKind;
import br.com.wdc.petshop.presentation.presenter.restricted.products.detail.ProductDetailKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.products.detail.ProductDetailScope;
import br.com.wdc.petshop.presentation.presenter.restricted.products.detail.ProductDetailTab;
import br.com.wdc.petshop.presentation.presenter.restricted.products.list.ProductListKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.products.list.ProductListScope;
import br.com.wdc.petshop.presentation.presenter.restricted.products.list.importing.ProductImportKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.products.list.importing.ProductImportScope;
import br.com.wdc.petshop.presentation.presenter.restricted.products.list.importing.ProductImportScope.ImportPhase;
import br.com.wdc.petshop.presentation.presenter.restricted.products.list.search.ProductSearchBoxScope;
import org.junit.After;
import org.junit.AfterClass;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

/** The products' section: the list with its panel and search box, the record, and the import. */
public class ProductsTest {

    private static TestServer server;

    private PetshopTestApplication app;

    @BeforeClass
    public static void startServer() throws Exception {
        server = new TestServer();
        Pace.set(0);
    }

    @AfterClass
    public static void stopServer() throws Exception {
        Pace.set(1);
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

    @Test
    public void theList_itsPanel_filtersAndSearchBox_inTheAddress() {
        signIn("ana");
        this.app.flip("products");
        assertSame(ProductListKeys.PLACE, this.app.lastPlace());
        assertEquals("products-list", address());
        var list = list();
        assertEquals(25, list.rows.get()
                .size());
        assertTrue(list.total.get() > 1000);
        assertFalse(list.categories.get()
                .isEmpty());
        assertFalse(list.tags.get()
                .isEmpty());
        assertEquals(5, list.priceBuckets.get()
                .size());
        assertEquals("the facets", 4, list.stockCounts.get()
                .size());
        assertTrue(list.canWrite.get());

        var root = list.categories.get()
                .stream()
                .filter(category -> category.parentId == null && category.count > 0)
                .findFirst()
                .orElseThrow();
        list.onCategory.run(root.id);
        assertEquals("products-list?pr-category=" + root.id, address());
        assertEquals(root.count, list.total.get());

        var tag = list.tags.get()
                .stream()
                .filter(each -> each.count > 0)
                .findFirst()
                .orElseThrow();
        list.onToggleTag.run(tag.tag);
        assertEquals(List.of(tag.tag), list.selectedTags.get());
        assertTrue(list.tags.get()
                .stream()
                .anyMatch(each -> each.tag.equals(tag.tag) && each.selected));
        assertEquals(tag.count, list.total.get());

        list.onPriceBucket.run(1);
        assertEquals(2000, list.priceMin.get()
                .intValue());
        assertTrue(address(), address().contains("pr-price=20..49.99"));
        assertTrue(list.rows.get()
                .stream()
                .allMatch(row -> row.price >= 2000 && row.price <= 4999));
        list.onPriceBucket.run(1);
        assertNull("the bucket again: no price filter", list.priceMin.get());

        list.onStock.run(StockFilter.ALERT);
        assertTrue(list.rows.get()
                .stream()
                .noneMatch(row -> row.stockStatus == StockStatus.OK));
        list.onRemoveFilter.run("tag:" + tag.tag);
        assertEquals(List.of(), list.selectedTags.get());
        list.onClearFilters.run();
        assertEquals("products-list", address());

        list.onSort.run(List.of(SortTerm.desc(ProductSort.PRICE)));
        list.onPageSize.run(50);
        assertEquals("products-list?pr-size=50&pr-sort=price%3Adesc", address());
        assertEquals(50, list.rows.get()
                .size());
        assertTrue(list.rows.get()
                .get(0).price >= list.rows.get()
                        .get(1).price);

        var box = (ProductSearchBoxScope) list.searchBox.get();
        var word = list.rows.get()
                .get(0).name.split(" ")[0];
        box.onSuggest.run(word.substring(0, 3));
        assertFalse(box.suggestions.get()
                .isEmpty());
        var picked = box.suggestions.get()
                .get(0);
        box.onPick.run(picked.id);
        assertTrue(box.suggestions.get()
                .isEmpty());
        assertEquals(picked.value, box.search.get());
        assertEquals(picked.count, list.total.get());
        assertTrue(address(), address().contains(picked.kind == SuggestionKind.SKU ? "pr-sku=" : "pr-name="));
        box.onSearch.run("  ");
        assertNull(list.name.get());
        assertNull(list.search.get());
    }

    @Test
    public void theRecord_opensFromTheList_editsSavesAndGoesBack() {
        signIn("ana");
        this.app.flip("products-list?pr-stock=ok");
        var list = list();
        var row = list.rows.get()
                .get(0);
        list.onOpen.run(row.id);
        assertSame(ProductDetailKeys.PLACE, this.app.lastPlace());
        assertEquals("products-detail?pr-stock=ok&pd-product=" + row.id, address());
        var record = record();
        assertEquals(row.name, record.title.get());
        assertEquals(row.name, record.name.get());
        assertEquals(4, record.levels.get()
                .size());
        assertFalse(record.categoryOptions.get()
                .isEmpty());
        assertFalse(record.dirty.get());
        assertNotNull(record.margin.get());

        record.onSyncName.run(row.name + " X");
        assertTrue(record.dirty.get());
        record.onSyncEan.run("123");
        assertNotNull(record.eanError.get());
        record.onDiscard.run();
        assertEquals(row.name, record.name.get());
        assertFalse(record.dirty.get());

        record.onTab.run(ProductDetailTab.STOCK);
        assertEquals("products-detail?pr-stock=ok&pd-product=" + row.id + "&pd-tab=stock", address());
        record.onSyncPrice.run("123.45");
        record.onSave.run();
        assertNotNull(record.notice.get());
        assertEquals("123.45", record.price.get());
        assertFalse(record.dirty.get());

        record.onBack.run();
        assertSame(ProductListKeys.PLACE, this.app.lastPlace());
        assertEquals("the list as it was", "products-list?pr-stock=ok", address());
    }

    @Test
    public void aNewProduct_savedThenDeleted() {
        signIn("ana");
        this.app.flip("products");
        list().onNew.run();
        assertEquals("products-detail", address());
        var record = record();
        assertNull(record.product.get());
        record.onSave.run();
        assertNotNull(record.nameError.get());
        assertNotNull(record.priceError.get());
        assertNotNull(record.categoryError.get());
        assertNull(record.product.get());

        record.onSyncName.run("Brinquedo de teste");
        record.onSyncPrice.run("19,90");
        record.onSyncCost.run("8,00");
        record.onSyncTags.run("Caes, natural");
        record.onCategory.run(record.categoryOptions.get()
                .get(0).id);
        record.onSupplier.run(record.supplierOptions.get()
                .get(0).id);
        assertEquals(5980, record.margin.get()
                .intValue());
        record.onSave.run();
        var id = record.product.get();
        assertNotNull(id);
        assertTrue(record.sku.get(), record.sku.get()
                .startsWith("PC-"));
        assertEquals("caes, natural", record.tags.get());
        assertEquals("products-detail?pd-product=" + id, address());

        record.onDelete.run();
        var question = (ConfirmScope<?>) this.app.getRootScope().dialog.get();
        question.onYes.run();
        assertSame(ProductListKeys.PLACE, this.app.lastPlace());
        assertEquals("products-list", address());
    }

    @Test
    public void theImport_reportsItsLines_andTellsTheList() throws Exception {
        signIn("ana");
        this.app.flip("products");
        var category = record0Category();
        var list = list();
        var before = list.total.get();
        list.onImport.run();
        assertSame(ProductImportKeys.PLACE, this.app.lastPlace());
        var dialog = importing();
        dialog.onTemplate.run();
        assertNotNull(dialog.template.get());

        var csv = "sku;name;category;price\n;Importado A;" + category + ";10,00\n;Importado B;" + category
                + ";12,00\n;;;\n";
        this.app.host.hold();
        dialog.onFile.run(chosen("produtos.csv", csv));
        this.app.host.runAllHeld();
        assertEquals(ImportPhase.DONE, dialog.phase.get());
        assertEquals(2, dialog.created.get()
                .intValue());
        assertEquals(1, dialog.errors.get()
                .size());
        assertEquals(100, dialog.progress.get()
                .intValue());
        assertEquals(3, dialog.total.get()
                .intValue());
        assertEquals("the list was told", before + 2, list.total.get()
                .intValue());

        dialog.onRestart.run();
        assertEquals(ImportPhase.CHOOSING, dialog.phase.get());
        this.app.host.hold();
        dialog.onFile.run(chosen("mais.csv", "sku;name;category;price\n;Importado C;" + category + ";5\n"));
        assertEquals(ImportPhase.IMPORTING, dialog.phase.get());
        dialog.onStop.run();
        this.app.host.runAllHeld();
        assertEquals(ImportPhase.FAILED, dialog.phase.get());
        assertNotNull(dialog.failure.get());
        dialog.onClose.run();
        assertNull(this.app.getRootScope().modal.get());
        list().onRefresh.run();
        assertEquals("stopped: nothing stays", before + 2, list().total.get()
                .intValue());
    }

    @Test
    public void theCategoryModel_editedInAWorkingCopy_andSavedWhole() {
        signIn("ana");
        this.app.flip("products");
        var root = list().categories.get()
                .stream()
                .filter(category -> category.parentId == null)
                .findFirst()
                .orElseThrow();
        list().onCategory.run(root.id);
        list().onCategories.run();
        assertSame(ProductCategoriesKeys.PLACE, this.app.lastPlace());
        assertEquals("products-categories?pr-category=" + root.id + "&pc-focus=" + root.id, address());
        var editor = categories();
        var before = editor.items.get()
                .size();
        assertEquals(root.name, editor.name.get());
        assertTrue(editor.focusHasChildren.get());
        assertFalse(editor.canDelete.get());
        assertNotNull(editor.deleteHint.get());
        assertTrue("the branch: the focus and its children", editor.graph.get().concepts.size() > 1);
        assertTrue(editor.graph.get().links.stream()
                .allMatch(link -> link.kind == LinkKind.CONTAINS || link.kind == LinkKind.IS_A || link.kind == LinkKind.COMPATIBLE_WITH));
        assertTrue("never inside itself or its descendants", editor.parentOptions.get()
                .stream()
                .noneMatch(option -> root.id.equals(option.id)));

        editor.onAddChild.run();
        var added = editor.focus.get();
        assertNotNull(added);
        assertEquals(before + 1, editor.items.get()
                .size());
        assertTrue(editor.dirty.get());
        assertTrue(editor.canDelete.get());
        editor.onSyncName.run("Categoria de teste");
        editor.onSyncAttributes.run("Cor\nTamanho\n\nCor");
        assertEquals(List.of("Cor", "Tamanho"), editor.graph.get().concepts.stream()
                .filter(concept -> concept.id.equals("c" + added))
                .findFirst()
                .orElseThrow().attributes);
        editor.onConnect.run("c" + added, "c" + root.id);
        assertEquals(1, editor.relations.get()
                .size());
        editor.onSave.run();
        assertNotNull(editor.notice.get());
        assertFalse(editor.dirty.get());
        assertTrue(editor.items.get()
                .stream()
                .anyMatch(item -> item.name.equals("Categoria de teste")));

        editor.onGraphView.run(GraphExtent.ALL);
        assertEquals("all", this.app.clientPersistentStore()
                .get(br.com.wdc.petshop.presentation.StorageKeys.CATEGORY_GRAPH));
        assertEquals(editor.items.get()
                .size(), editor.graph.get().concepts.size());
        editor.onMoveConcept.run("c" + added, 120, 80);
        assertTrue(this.app.clientPersistentStore()
                .get(br.com.wdc.petshop.presentation.StorageKeys.CATEGORY_PLACES)
                .contains("c" + added + ":120,80"));

        editor.onDelete.run();
        assertEquals(before, editor.items.get()
                .size());
        editor.onSave.run();
        assertFalse(editor.dirty.get());

        editor.onShowProducts.run();
        assertSame(ProductListKeys.PLACE, this.app.lastPlace());
        assertEquals(root.count, list().total.get());
    }

    // :: Helpers

    /** A leaf category, from a new record's choices. */
    private long record0Category() {
        var list = list();
        list.onNew.run();
        var id = record().categoryOptions.get()
                .get(0).id;
        record().onBack.run();
        return id;
    }

    private ChosenFile chosen(String name, String text) {
        var content = text.getBytes(StandardCharsets.UTF_8);
        return this.app.keepClientFile(name, "text/csv", content.length, () -> content);
    }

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

    private ProductListScope list() {
        return (ProductListScope) shell().content.get();
    }

    private ProductDetailScope record() {
        return (ProductDetailScope) shell().content.get();
    }

    private ProductCategoriesScope categories() {
        return (ProductCategoriesScope) shell().content.get();
    }

    private ProductImportScope importing() {
        return (ProductImportScope) this.app.getRootScope().modal.get();
    }
}
