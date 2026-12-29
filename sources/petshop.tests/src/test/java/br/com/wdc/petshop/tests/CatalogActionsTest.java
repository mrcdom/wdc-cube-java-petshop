package br.com.wdc.petshop.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import br.com.wdc.framework.api.ActionRunner;
import br.com.wdc.framework.api.Api;
import br.com.wdc.framework.api.ApiError;
import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.commons.lang.SortTerm;
import br.com.wdc.petshop.api.catalog.CatalogStructs;
import br.com.wdc.petshop.api.catalog.CatalogStructs.CategoryFields;
import br.com.wdc.petshop.api.catalog.CatalogStructs.CategoryRelationKind;
import br.com.wdc.petshop.api.catalog.CatalogStructs.CategoryRow;
import br.com.wdc.petshop.api.catalog.CatalogStructs.ProductFields;
import br.com.wdc.petshop.api.catalog.CatalogStructs.ProductRow;
import br.com.wdc.petshop.api.catalog.CatalogStructs.ProductSort;
import br.com.wdc.petshop.api.catalog.CatalogStructs.StockFilter;
import br.com.wdc.petshop.api.catalog.CatalogStructs.StockStatus;
import br.com.wdc.petshop.api.catalog.CategoryQuery;
import br.com.wdc.petshop.api.catalog.CategoryUpdate;
import br.com.wdc.petshop.api.catalog.CategoryUpdate.CategoryModel;
import br.com.wdc.petshop.api.catalog.ProductCreate;
import br.com.wdc.petshop.api.catalog.ProductDelete;
import br.com.wdc.petshop.api.catalog.ProductFacetsGet;
import br.com.wdc.petshop.api.catalog.ProductFacetsGet.CategoryCount;
import br.com.wdc.petshop.api.catalog.ProductFacetsGet.StockCount;
import br.com.wdc.petshop.api.catalog.ProductGet;
import br.com.wdc.petshop.api.catalog.ProductImport;
import br.com.wdc.petshop.api.catalog.ProductImport.ImportError;
import br.com.wdc.petshop.api.catalog.ProductImport.ImportFile;
import br.com.wdc.petshop.api.catalog.ProductImport.ImportProgress;
import br.com.wdc.petshop.api.catalog.ProductQuery;
import br.com.wdc.petshop.api.catalog.ProductSuggest;
import br.com.wdc.petshop.api.catalog.ProductSuggest.SuggestionKind;
import br.com.wdc.petshop.api.catalog.ProductUpdate;
import br.com.wdc.petshop.api.catalog.TagQuery;
import br.com.wdc.petshop.api.impl.Pace;
import br.com.wdc.petshop.i18n.PetshopMessages;
import br.com.wdc.petshop.presentation.ApiErrorMessages;
import br.com.wdc.petshop.presentation.presenter.account.signin.SignInScope;
import org.junit.After;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

/**
 * The catalog's actions: the list with its filters, facets and suggestions, a product's registration, the import, and
 * the categories.
 */
public class CatalogActionsTest {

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

    /** A leaf category with products, and its root. */
    private static long[] leafAndRoot(ActionRunner actions) {
        var categories = actions.run(new CategoryQuery())
                .categories();
        var parents = categories.stream()
                .map(CategoryRow::parentId)
                .collect(Collectors.toSet());
        var leaf = categories.stream()
                .filter(category -> !parents.contains(category.id()) && category.productCount() > 0
                        && category.parentId() != null)
                .findFirst()
                .orElseThrow();
        var root = leaf;
        while (root.parentId() != null) {
            var parentId = root.parentId();
            root = categories.stream()
                    .filter(category -> category.id()
                            .equals(parentId))
                    .findFirst()
                    .orElseThrow();
        }
        return new long[] { leaf.id(), root.id() };
    }

    // :: The list

    @Test
    public void theList_itsFilters_order_facetsAndSuggestions() {
        var actions = as("bruno");
        var all = actions.run(new ProductQuery());
        assertTrue(all.page()
                .totalItems() > 1000);
        var ids = leafAndRoot(actions);
        var ofRoot = actions.run(new ProductQuery()
                .withCategoryId(ids[1])
                .withSize(100))
                .page();
        assertTrue("a root holds its descendants' products", ofRoot.totalItems() >= actions.run(new ProductQuery()
                .withCategoryId(ids[0]))
                .page()
                .totalItems());
        assertTrue(ofRoot.items()
                .stream()
                .allMatch(row -> !row.categoryPath()
                        .isEmpty()));

        var cheap = actions.run(new ProductQuery()
                .withPriceMin(1000)
                .withPriceMax(1999)
                .withSort(List.of(SortTerm.desc(ProductSort.PRICE)))
                .withSize(50))
                .page()
                .items();
        assertTrue(cheap.stream()
                .allMatch(row -> row.price() >= 1000 && row.price() <= 1999));
        for (var i = 1; i < cheap.size(); i++) {
            assertTrue(cheap.get(i - 1)
                    .price() >= cheap.get(i)
                            .price());
        }
        assertFails(CatalogStructs.Error.PRICE_RANGE, () -> actions.run(new ProductQuery()
                .withPriceMin(100)
                .withPriceMax(50)));

        var alerts = actions.run(new ProductQuery()
                .withUnitId(1L)
                .withStock(StockFilter.ALERT)
                .withSize(100))
                .page();
        assertTrue(alerts.items()
                .stream()
                .noneMatch(row -> row.stockStatus() == StockStatus.OK));

        var tags = actions.run(new TagQuery())
                .tags();
        assertFalse(tags.isEmpty());
        // the most used first, then by name: the counts compared as numbers (two boxes of 300 are not the same box)
        for (var i = 1; i < tags.size(); i++) {
            var before = tags.get(i - 1);
            var after = tags.get(i);
            assertTrue(before + " before " + after, before.count() > after.count() || before.count()
                    .equals(after.count())
                    && before.tag()
                            .compareTo(after.tag()) < 0);
        }
        var tag = tags.get(0)
                .tag();
        var tagged = actions.run(new ProductQuery()
                .withTags(List.of(tag))
                .withSize(100))
                .page();
        assertEquals(tags.get(0)
                .count()
                .intValue(),
                tagged.totalItems()
                        .intValue());
        assertTrue(tagged.items()
                .stream()
                .allMatch(row -> row.tags()
                        .contains(tag)));

        var facets = actions.run(new ProductFacetsGet()
                .withUnitId(1L)
                .withCategoryId(ids[1]))
                .facets();
        assertEquals(ofRoot.totalItems(), facets.total());
        assertEquals("the categories counted without their own filter", all.page()
                .totalItems()
                .intValue(),
                facets.categories()
                        .stream()
                        .mapToInt(CategoryCount::count)
                        .sum());
        assertEquals(List.of(StockFilter.values()), facets.stock()
                .stream()
                .map(StockCount::status)
                .toList());
        var stock = facets.stock();
        assertEquals("ALERT is LOW and OUT_OF_STOCK", stock.get(1)
                .count()
                + stock.get(2)
                        .count(),
                stock.get(3)
                        .count()
                        .intValue());
        assertEquals(facets.total()
                .intValue(),
                stock.get(0)
                        .count()
                        + stock.get(3)
                                .count());
        assertEquals(CatalogStructs.PRICE_BUCKETS.size(), facets.prices()
                .size());

        var name = all.page()
                .items()
                .get(0)
                .name();
        var word = name.split(" ")[0];
        var suggestions = actions.run(new ProductSuggest().withSearch(word.toLowerCase()))
                .suggestions();
        assertFalse(suggestions.isEmpty());
        assertTrue(suggestions.size() <= CatalogStructs.SUGGESTIONS_MAX);
        var first = suggestions.get(0);
        if (first.kind() == SuggestionKind.NAME) {
            assertEquals("chosen, the list holds its count", first.count(), actions.run(new ProductQuery().withName(
                    first.value()))
                    .page()
                    .totalItems());
        }
        assertTrue(actions.run(new ProductSuggest().withSearch(" "))
                .suggestions()
                .isEmpty());
    }

    // :: A product's registration

    @Test
    public void aProduct_registeredChanged_andDeletedOrDeactivated() {
        var manager = as("ana");
        var ids = leafAndRoot(manager);
        var fields = new ProductFields("Petisco de teste", "", ids[0], 1L, List.of("caes", "natural"), 1990, 900, true);
        ProductRow created = manager.run(new ProductCreate().withFields(fields))
                .product();
        assertTrue(created.sku(), created.sku()
                .matches("PC-\\d{5,}"));
        assertEquals(List.of("caes", "natural"), created.tags());
        var detail = manager.run(new ProductGet().withProductId(created.id()))
                .product();
        assertEquals("no stock at every unit", 4, detail.levels()
                .size());
        assertTrue(detail.levels()
                .stream()
                .allMatch(level -> level.quantity() == 0));

        assertFails(CatalogStructs.Error.CATEGORY_NOT_LEAF, () -> manager.run(new ProductCreate().withFields(
                new ProductFields("X", "", ids[1], 1L, List.of(), 100, 50, true))));
        assertFails(CatalogStructs.Error.EAN_INVALID, () -> manager.run(new ProductCreate().withFields(
                new ProductFields("X", "7891000100104", ids[0], 1L, List.of(), 100, 50, true))));
        assertFails(CatalogStructs.Error.TAG_INVALID, () -> manager.run(new ProductCreate().withFields(
                new ProductFields("X", "", ids[0], 1L, List.of("Cães"), 100, 50, true))));
        assertFails(CatalogStructs.Error.SUPPLIER_MISSING, () -> manager.run(new ProductCreate().withFields(
                new ProductFields("X", "", ids[0], 999_999L, List.of(), 100, 50, true))));
        assertFails(CatalogStructs.Error.INVALID_PRICE, () -> manager.run(new ProductCreate().withFields(
                new ProductFields("X", "", ids[0], 1L, List.of(), -1, 50, true))));
        assertFails(CatalogStructs.Error.INVALID_NAME, () -> manager.run(new ProductCreate().withFields(
                new ProductFields(" ", "", ids[0], 1L, List.of(), 100, 50, true))));

        var changed = manager.run(new ProductUpdate()
                .withProductId(created.id())
                .withFields(new ProductFields("Petisco de teste 2", "7891000100103", ids[0], 1L, List.of("gatos"),
                        2490, 900, true)))
                .product();
        assertEquals("Petisco de teste 2", changed.name());
        assertEquals("7891000100103", changed.ean());
        assertEquals(List.of("gatos"), changed.tags());
        var other = manager.run(new ProductQuery().withSize(1))
                .page()
                .items()
                .get(0);
        assertFails(CatalogStructs.Error.EAN_TAKEN, () -> manager.run(new ProductUpdate()
                .withProductId(other.id())
                .withFields(new ProductFields(other.name(), "7891000100103", other.categoryId(), other.supplierId(),
                        other.tags(), other.price(), other.cost(), true))));

        assertFalse("no sales: deleted", manager.run(new ProductDelete().withProductId(created.id()))
                .result()
                .deactivated());
        assertFails(CatalogStructs.Error.PRODUCT_NOT_FOUND, () -> manager.run(new ProductGet().withProductId(created
                .id())));
        var sold = manager.run(new ProductQuery()
                .withSort(List.of(SortTerm.asc(ProductSort.STOCK)))
                .withSize(1))
                .page()
                .items()
                .get(0);
        // the seed's history sold most products: one of the first ones by sales
        var deleted = manager.run(new ProductDelete().withProductId(sold.id()))
                .result();
        if (deleted.deactivated()) {
            assertFalse(manager.run(new ProductGet().withProductId(sold.id()))
                    .product()
                    .active());
        }

        var clerk = as("bruno");
        assertFails(Api.Error.FORBIDDEN, () -> clerk.run(new ProductCreate().withFields(fields)));
    }

    // :: The import

    @Test
    public void theImport_registersChangesAndReportsItsLines() {
        var manager = as("ana");
        var ids = leafAndRoot(manager);
        var existing = manager.run(new ProductQuery().withSize(1))
                .page()
                .items()
                .get(0);
        var csv = """
                sku;name;category;price;cost;supplier;ean;tags
                ;Importado um;%d;12,50;;1;;caes|natural
                %s;;;99,90;;;;
                PC-99999;X;%d;1;;;;
                ;;%d;5;;;;
                ;Sem preço;%d;;;;;
                ;"Aspas; e ponto e vírgula";%d;1.234,56;600;2;;
                """.formatted(ids[0], existing.sku(), ids[0], ids[0], ids[0], ids[0]);
        var reports = new ArrayList<ImportProgress>();
        var result = manager.run(new ProductImport().withFile(new ImportFile(csv)), reports::add)
                .result();
        assertEquals(2, result.created()
                .intValue());
        assertEquals(1, result.updated()
                .intValue());
        assertEquals(List.of(4, 5, 6), result.errors()
                .stream()
                .map(ImportError::line)
                .toList());
        assertTrue(result.errors()
                .get(0)
                .message(),
                result.errors()
                        .get(0)
                        .message()
                        .contains("PC-99999"));
        assertEquals(new ImportProgress(6, 6), reports.get(reports.size() - 1));
        assertEquals(9990, manager.run(new ProductGet().withProductId(existing.id()))
                .product()
                .price()
                .intValue());
        var quoted = manager.run(new ProductQuery().withName("Aspas; e ponto e vírgula"))
                .page()
                .items();
        assertEquals(1, quoted.size());
        assertEquals(123456, quoted.get(0)
                .price()
                .intValue());

        assertFails(CatalogStructs.Error.FILE_EMPTY, () -> manager.run(new ProductImport().withFile(new ImportFile(
                " \n"))));
        assertFails(CatalogStructs.Error.COLUMN_MISSING, () -> manager.run(new ProductImport().withFile(
                new ImportFile("sku;name\n;X"))));
    }

    @Test
    public void theImport_readsAQuotedLineBreak_andRefusesAWrongKeyByItsName() {
        var manager = as("ana");
        var leaf = leafAndRoot(manager)[0];
        var csv = "﻿" + """
                name,category,price,supplier
                "Duas
                linhas",%d,"7,00",1
                Categoria errada,abc,1,1
                Fornecedor errado,%d,1,x
                """.formatted(leaf, leaf);
        var result = manager.run(new ProductImport().withFile(new ImportFile(csv)), _ -> {
        })
                .result();
        assertEquals(1, result.created()
                .intValue());
        assertEquals("each error at the line its record starts", List.of(4, 5), result.errors()
                .stream()
                .map(ImportError::line)
                .toList());
        assertTrue(wordings(CatalogStructs.Error.CATEGORY_MISSING).contains(result.errors()
                .get(0)
                .message()));
        assertTrue(wordings(CatalogStructs.Error.SUPPLIER_MISSING).contains(result.errors()
                .get(1)
                .message()));
        var imported = manager.run(new ProductQuery().withName("Duas\nlinhas"))
                .page()
                .items();
        assertEquals(1, imported.size());
        assertEquals(700, imported.get(0)
                .price()
                .intValue());
    }

    /** An error's text in each language of the catalog. */
    private static Set<String> wordings(CatalogStructs.Error error) {
        var key = ApiErrorMessages.keyOf(error);
        return java.util.Arrays.stream(PetshopMessages.LANGUAGES)
                .map(language -> PetshopMessages.text(language, key))
                .collect(Collectors.toSet());
    }

    // :: The categories

    @Test
    public void theCategoryModel_savedWhole_andChecked() {
        var manager = as("ana");
        var before = manager.run(new CategoryQuery())
                .categories();
        var model = new ArrayList<CategoryFields>(before.stream()
                .map(row -> new CategoryFields(row.id(), row.parentId(), row.name(), row.attributes(), row
                        .relations()))
                .toList());
        var root = before.stream()
                .filter(row -> row.parentId() == null)
                .findFirst()
                .orElseThrow();
        var newId = before.stream()
                .mapToLong(CategoryRow::id)
                .max()
                .orElseThrow() + 1;
        model.add(new CategoryFields(newId, root.id(), "Categoria de teste", List.of("Cor"), List.of(
                new CatalogStructs.Relation(CategoryRelationKind.COMPATIBLE_WITH, root.id()))));
        var saved = manager.run(new CategoryUpdate().withModel(new CategoryModel(model)))
                .categories();
        assertEquals(before.size() + 1, saved.size());
        var added = saved.get(saved.size() - 1);
        assertEquals("Categoria de teste", added.name());
        assertEquals(List.of("Cor"), added.attributes());
        assertEquals(1, added.relations()
                .size());

        var used = before.stream()
                .filter(row -> row.productCount() > 0 && before.stream()
                        .noneMatch(other -> row.id()
                                .equals(other.parentId())))
                .findFirst()
                .orElseThrow();
        assertFails(CatalogStructs.Error.CATEGORY_IN_USE, () -> manager.run(new CategoryUpdate().withModel(
                new CategoryModel(model.stream()
                        .filter(fields -> !fields.id()
                                .equals(used.id()))
                        .toList()))));
        var cycled = new ArrayList<>(model);
        cycled.set(cycled.indexOf(cycled.stream()
                .filter(fields -> fields.id()
                        .equals(root.id()))
                .findFirst()
                .orElseThrow()), new CategoryFields(root.id(), newId, root.name(), root.attributes(),
                        root
                                .relations()));
        assertFails(CatalogStructs.Error.CYCLE, () -> manager.run(new CategoryUpdate().withModel(new CategoryModel(
                cycled))));
        var orphan = new ArrayList<>(model);
        orphan.add(new CategoryFields(newId + 1, 999_999L, "Órfã", List.of(), List.of()));
        assertFails(CatalogStructs.Error.PARENT_MISSING, () -> manager.run(new CategoryUpdate().withModel(
                new CategoryModel(orphan))));

        // the test's category leaves again
        var back = manager.run(new CategoryUpdate().withModel(new CategoryModel(model.subList(0, model.size() - 1))))
                .categories();
        assertEquals(before.size(), back.size());
        assertNotNull(back);
    }
}
