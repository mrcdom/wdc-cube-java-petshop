package br.com.wdc.petshop.tests;

import static br.com.wdc.framework.domain.projection.ProjectionValues.PV;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.function.Consumer;

import br.com.wdc.framework.commons.lang.SortTerm;
import br.com.wdc.framework.domain.criteria.Criterion;
import br.com.wdc.framework.domain.exception.InvalidRequestException;
import br.com.wdc.petshop.domain.PetshopAmbient;
import br.com.wdc.petshop.domain.PetshopTransactions;
import br.com.wdc.petshop.domain.category.Category;
import br.com.wdc.petshop.domain.category.CategoryAttribute;
import br.com.wdc.petshop.domain.category.CategoryCriteria;
import br.com.wdc.petshop.domain.category.CategoryRelation;
import br.com.wdc.petshop.domain.category.CategoryRelationKind;
import br.com.wdc.petshop.domain.category.CategoryRepository;
import br.com.wdc.petshop.domain.product.Product;
import br.com.wdc.petshop.domain.product.ProductCriteria;
import br.com.wdc.petshop.domain.product.ProductRepository;
import br.com.wdc.petshop.domain.product.ProductTag;
import br.com.wdc.petshop.domain.stocklevel.StockLevel;
import br.com.wdc.petshop.domain.stocklevel.StockLevelCriteria;
import br.com.wdc.petshop.domain.stocklevel.StockLevelKey;
import br.com.wdc.petshop.domain.stocklevel.StockLevelRepository;
import br.com.wdc.petshop.domain.stocklevel.StockStatus;
import br.com.wdc.petshop.domain.supplier.Supplier;
import br.com.wdc.petshop.domain.supplier.SupplierContact;
import br.com.wdc.petshop.domain.supplier.SupplierCriteria;
import br.com.wdc.petshop.domain.supplier.SupplierRepository;
import br.com.wdc.petshop.domain.unit.Unit;
import br.com.wdc.petshop.i18n.PetshopMessages.Language;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

/** The categories, the suppliers, the products and the stock over the seeded database. */
public class CatalogRepositoryTest {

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

    private static CategoryRepository categories(Language language) {
        return CategoryRepository.BEAN.get()
                .with(in(language));
    }

    private static ProductRepository products(PetshopAmbient ambient) {
        return ProductRepository.BEAN.get()
                .with(ambient);
    }

    private static void rolledBack(Consumer<Void> work) {
        PetshopTransactions.BEAN.get()
                .required(tx -> {
                    tx.setRollbackOnly();
                    work.accept(null);
                });
    }

    private static Category treeProjection() {
        return categories(Language.EN_US).newProjection()
                .withProductCount(PV.i32)
                .withAttributes(PV.singletonList(new CategoryAttribute()
                        .withPosition(PV.i32)
                        .withName(PV.str), null))
                .withRelations(PV.singletonList(new CategoryRelation()
                        .withKind(CategoryRelationKind.IS_A)
                        .withTarget(new Category()
                                .withId(PV.i64)
                                .withName(PV.str)),
                        null))
                .withChildren(PV.singletonList(new Category()
                        .withId(PV.i64)
                        .withName(PV.str), null));
    }

    // :: Categories

    @Test
    public void theTree_hasItsRoots_children_andAttributes_inTheLanguage() {
        var roots = categories(Language.PT_BR).fetch(new CategoryCriteria()
                .withParentId(Criterion::isNull)
                .withProjection(treeProjection()), 0, 100);
        assertFalse(roots.isEmpty());
        var food = roots.get(0);
        assertEquals("Alimentação", food.name());
        assertEquals(List.of("Espécie", "Fase da vida", "Peso líquido", "Sabor"), food.attributes()
                .stream()
                .map(CategoryAttribute::name)
                .toList());
        assertEquals("Ração para cães", food.children()
                .get(0)
                .name());
        assertEquals(60, categories(Language.EN_US).count(new CategoryCriteria()));
        var puppy = categories(Language.EN_US).fetchById(3L, treeProjection());
        assertEquals("Puppy Food", puppy.name());
        assertEquals(CategoryRelationKind.COMPATIBLE_WITH, puppy.relations()
                .get(0)
                .kind());
        assertEquals(ProductRepository.BEAN.get()
                .count(new ProductCriteria().withCategoryId(3L)),
                puppy.productCount()
                        .intValue());
    }

    @Test
    public void anAttributesName_isWrittenInTheLanguage_andTheOthersKeepTheirs() {
        rolledBack(_ -> {
            var pt = categories(Language.PT_BR);
            var before = pt.fetchById(1L, treeProjection());
            var renamed = pt.fetchById(1L, treeProjection());
            renamed.withAttributes(List.of(new CategoryAttribute().withName("Espécie animal"), before.attributes()
                    .get(1), new CategoryAttribute().withName("Peso"),
                    before.attributes()
                            .get(3),
                    new CategoryAttribute().withName("Marca")));
            assertTrue(pt.update(renamed, before, treeProjection()));
            assertEquals(List.of("Espécie animal", "Fase da vida", "Peso", "Sabor", "Marca"), pt.fetchById(1L,
                    treeProjection())
                    .attributes()
                    .stream()
                    .map(CategoryAttribute::name)
                    .toList());
            assertEquals("the default stays, a new one fills it", List.of("Species", "Life Stage", "Net Weight",
                    "Flavor", "Marca"),
                    categories(Language.EN_US).fetchById(1L, treeProjection())
                            .attributes()
                            .stream()
                            .map(CategoryAttribute::name)
                            .toList());
        });
    }

    @Test
    public void aCategoryWithProducts_isNotDeleted() {
        var categories = categories(Language.EN_US);
        var withProducts = new CategoryCriteria().withCategoryId(3L);
        assertThrows(InvalidRequestException.class, () -> categories.delete(withProducts));
    }

    // :: Suppliers

    @Test
    public void theSuppliers_bringTheirContacts_andAreFoundByAContactsName() {
        var projection = SupplierRepository.BEAN.get()
                .newProjection()
                .withProductCount(PV.i32)
                .withContacts(PV.singletonList(new SupplierContact()
                        .withPosition(PV.i32)
                        .withName(PV.str)
                        .withPhone(PV.str)
                        .withEmail(PV.str), null));
        var first = SupplierRepository.BEAN.get()
                .fetchById(1L, projection);
        assertEquals("Laboratório Mantiqueira Eireli", first.name());
        var contact = first.contacts()
                .get(0);
        var surname = contact.name()
                .split(" ")[1];
        var found = SupplierRepository.BEAN.get()
                .fetch(new SupplierCriteria()
                        .withSearch(surname.toUpperCase())
                        .withProjection(projection), 0, 100);
        assertTrue(found.stream()
                .anyMatch(s -> s.id() == 1L));
        assertEquals(ProductRepository.BEAN.get()
                .count(new ProductCriteria().withSupplierId(1L)),
                first.productCount()
                        .intValue());
    }

    @Test
    public void aSuppliersContacts_areRewrittenWhenTheyChange() {
        rolledBack(_ -> {
            var repo = SupplierRepository.BEAN.get();
            var supplier = new Supplier()
                    .withName("Rações do Vale Ltda")
                    .withCnpj("11222333000181")
                    .withLeadDays(3)
                    .withContacts(List.of(new SupplierContact()
                            .withName("Ana Souza")
                            .withPhone("1130000000")
                            .withEmail("ana@vale.example")));
            assertTrue(repo.insert(supplier));
            var projection = repo.newProjection()
                    .withContacts(PV.singletonList(new SupplierContact()
                            .withName(PV.str)
                            .withPhone(PV.str)
                            .withEmail(PV.str), null));
            var read = repo.fetchById(supplier.id(), projection);
            var changed = repo.fetchById(supplier.id(), projection)
                    .withContacts(List.of(read.contacts()
                            .get(0),
                            new SupplierContact().withName("Bruno Lima")));
            assertTrue(repo.update(changed, read, projection));
            var after = repo.fetchById(supplier.id(), projection);
            assertEquals(2, after.contacts()
                    .size());
            assertEquals("empty when none", "", after.contacts()
                    .get(1)
                    .email());
            assertEquals(1, repo.delete(new SupplierCriteria().withSupplierId(supplier.id())));
        });
    }

    // :: Products

    @Test
    public void aProduct_bringsItsNameInTheLanguage_itsTags_andItsStock() {
        var projection = products(in(Language.PT_BR)).newProjection()
                .withStock(PV.i32)
                .withMinimum(PV.i32)
                .withTags(PV.singletonList(new ProductTag().withTag(PV.str), null));
        var first = products(in(Language.PT_BR)).fetchById(1L, projection);
        assertEquals("Osso Nó Focinho Feliz Natural G", first.name());
        assertEquals("Osso Nó Focinho Feliz", first.line());
        assertEquals(List.of("caes", "premium"), first.tags()
                .stream()
                .map(ProductTag::tag)
                .toList());
        var levels = StockLevelRepository.BEAN.get()
                .fetch(new StockLevelCriteria().withProductId(1L), 0, 10);
        assertEquals(4, levels.size());
        assertEquals("every unit's", levels.stream()
                .mapToInt(StockLevel::quantity)
                .sum(),
                first.stock()
                        .intValue());
        var ofUnit2 = products(in(Language.PT_BR).withStockUnit(2L)).fetchById(1L, projection);
        assertEquals("the unit's", levels.get(1)
                .quantity(), ofUnit2.stock());
        assertEquals(levels.get(1)
                .minimum(), ofUnit2.minimum());
    }

    @Test
    public void theSearch_findsEveryWord_inTheNameOrTheCategory_accentsAside() {
        var repo = products(in(Language.PT_BR));
        var projection = repo.newProjection()
                .withCategory(new Category()
                        .withId(PV.i64)
                        .withName(PV.str));
        var found = repo.fetch(new ProductCriteria()
                .withSearch("RACAO filhotes")
                .withProjection(projection), 0, 1000);
        assertFalse(found.isEmpty());
        for (var product : found) {
            var text = (product.name() + " " + product.category()
                    .name()).toLowerCase();
            assertTrue(text, text.contains("ração") && text.contains("filhote"));
        }
        assertTrue(repo.count(new ProductCriteria().withSearch("PC-00001")) >= 1);
        assertEquals("in English, the English names", 0,
                products(in(Language.EN_US)).count(new ProductCriteria().withSearch(
                        "ração filhotes")));
    }

    @Test
    public void theTags_askForEveryOneOfThem() {
        var repo = products(in(Language.EN_US));
        var dogs = repo.count(new ProductCriteria().withTags(tags -> tags.all(List.of("caes"))));
        var premiumDogs = repo.count(new ProductCriteria().withTags(tags -> tags.all(List.of("caes", "premium"))));
        assertTrue(premiumDogs > 0 && premiumDogs < dogs);
    }

    @Test
    public void theStockStatus_followsTheUnitsLevels() {
        var unit = in(Language.EN_US).withStockUnit(3L);
        var repo = products(unit);
        var out = repo.count(new ProductCriteria().withStockStatus(StockStatus.OUT_OF_STOCK));
        var levels = StockLevelRepository.BEAN.get();
        assertEquals(levels.count(new StockLevelCriteria()
                .withUnitId(3L)
                .withQuantity(quantity -> quantity.le(0))), out);
        var alerts = repo.count(new ProductCriteria().withAlert(true));
        assertEquals(levels.count(new StockLevelCriteria()
                .withUnitId(3L)
                .withAlert(true)), alerts);
        assertEquals(alerts, out + repo.count(new ProductCriteria().withStockStatus(StockStatus.LOW)));

        var projection = repo.newProjection()
                .withStock(PV.i32);
        var top = repo.fetch(new ProductCriteria()
                .withOrderBy(SortTerm.desc(ProductCriteria.Field.STOCK))
                .withProjection(projection), 0, 20);
        for (var i = 1; i < top.size(); i++) {
            assertTrue(top.get(i - 1)
                    .stock() >= top.get(i)
                            .stock());
        }
    }

    @Test
    public void aProductWithStock_isNotDeleted_andANewOneIs() {
        var products = products(in(Language.EN_US));
        var sold = new ProductCriteria().withProductId(1L);
        assertThrows(InvalidRequestException.class, () -> products.delete(sold));
        rolledBack(_ -> {
            var repo = products(in(Language.IT_IT));
            var product = new Product()
                    .withSku("PC-99999")
                    .withEan("7890000000002")
                    .withName("Collare luminoso")
                    .withCategory(new Category().withId(3L))
                    .withSupplier(new Supplier().withId(1L))
                    .withPrice(4990)
                    .withCost(2500)
                    .withTags(List.of(new ProductTag().withTag("caes"), new ProductTag().withTag("lancamento")));
            assertTrue(repo.insert(product));
            assertEquals("a new one fills the default too", "Collare luminoso", products(in(Language.EN_US)).fetchById(
                    product.id(), null)
                    .name());
            assertEquals(1, repo.count(new ProductCriteria()
                    .withTags(tags -> tags.all(List.of("lancamento", "caes")))
                    .withProductId(product.id())));
            assertEquals(1, repo.delete(new ProductCriteria().withProductId(product.id())));
        });
    }

    // :: Stock levels

    @Test
    public void aLevelsWrite_keepsTheProductsSums() {
        rolledBack(_ -> {
            var levels = StockLevelRepository.BEAN.get();
            var key = new StockLevelKey(2L, 1L);
            var before = levels.fetchById(key, null);
            var sumBefore = products(in(Language.EN_US)).fetchById(2L, products(in(Language.EN_US)).newProjection()
                    .withStock(PV.i32))
                    .stock();
            var changed = levels.fetchById(key, null)
                    .withQuantity(before.quantity() + 7);
            assertTrue(levels.update(changed, before, null));
            var projection = products(in(Language.EN_US)).newProjection()
                    .withStock(PV.i32)
                    .withMinimum(PV.i32);
            assertEquals(sumBefore + 7, products(in(Language.EN_US)).fetchById(2L, projection)
                    .stock()
                    .intValue());
            assertEquals(1, levels.delete(new StockLevelCriteria()
                    .withProductId(2L)
                    .withUnitId(1L)));
            assertEquals(sumBefore - before.quantity(), products(in(Language.EN_US)).fetchById(2L, projection)
                    .stock()
                    .intValue());
            assertTrue(levels.insert(new StockLevel()
                    .withProduct(new Product().withId(2L))
                    .withUnit(new Unit().withId(1L))
                    .withQuantity(1)));
            var after = levels.fetchById(key, null);
            assertEquals("", after.batch());
            assertEquals(0, after.minimum()
                    .intValue());
        });
    }

    @Test
    public void theTotalsByProduct_areTheProductsSums() {
        var totals = StockLevelRepository.BEAN.get()
                .totalsByProduct(new StockLevelCriteria().withProductId(productId -> productId.le(50L)));
        assertEquals(50, totals.size());
        var projection = products(in(Language.EN_US)).newProjection()
                .withStock(PV.i32)
                .withMinimum(PV.i32);
        var products = products(in(Language.EN_US)).fetch(new ProductCriteria()
                .withProductId(productId -> productId.le(50L))
                .withProjection(projection), 0, 50);
        for (var i = 0; i < 50; i++) {
            assertEquals(products.get(i)
                    .stock()
                    .longValue(),
                    totals.get(i)
                            .quantity());
            assertEquals(products.get(i)
                    .minimum()
                    .longValue(),
                    totals.get(i)
                            .minimum());
            assertTrue(totals.get(i)
                    .positive() >= totals.get(i)
                            .quantity());
        }
        assertNotNull(totals.get(0));
    }
}
