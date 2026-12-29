package br.com.wdc.petshop.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.List;
import java.util.function.Supplier;

import br.com.wdc.framework.api.ActionRunner;
import br.com.wdc.petshop.api.cash.CashRegisterCreate;
import br.com.wdc.petshop.api.cash.CashRegisterCreate.NewRegister;
import br.com.wdc.petshop.api.cash.CashRegisterQuery;
import br.com.wdc.petshop.api.catalog.CatalogStructs.CategoryFields;
import br.com.wdc.petshop.api.catalog.CategoryQuery;
import br.com.wdc.petshop.api.catalog.CategoryUpdate;
import br.com.wdc.petshop.api.catalog.CategoryUpdate.CategoryModel;
import br.com.wdc.petshop.api.catalog.ProductFacetsGet;
import br.com.wdc.petshop.api.catalog.ProductQuery;
import br.com.wdc.petshop.api.customer.CustomerFacetsGet;
import br.com.wdc.petshop.api.pet.BreedQuery;
import br.com.wdc.petshop.api.pet.PetFacetsGet;
import br.com.wdc.petshop.api.pet.SpeciesQuery;
import br.com.wdc.petshop.api.report.DashboardGet;
import br.com.wdc.petshop.api.report.StateReportGet;
import br.com.wdc.petshop.api.sale.PaymentAuthorize;
import br.com.wdc.petshop.api.sale.PaymentAuthorize.Payments;
import br.com.wdc.petshop.api.sale.SaleCreate;
import br.com.wdc.petshop.api.sale.SaleCreate.NewSale;
import br.com.wdc.petshop.api.sale.SaleStructs.Payment;
import br.com.wdc.petshop.api.sale.SaleStructs.PaymentMethod;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleItemInput;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleItemKind;
import br.com.wdc.petshop.api.sale.SaleUpdate;
import br.com.wdc.petshop.api.sale.SaleUpdate.SaleChanges;
import br.com.wdc.petshop.api.service.ServicePriceUpdate;
import br.com.wdc.petshop.api.service.ServicePriceUpdate.PriceTable;
import br.com.wdc.petshop.api.service.ServiceQuery;
import br.com.wdc.petshop.api.service.ServiceStructs.ServicePrices;
import br.com.wdc.petshop.api.stock.InventoryCreate;
import br.com.wdc.petshop.api.stock.InventoryCreate.Count;
import br.com.wdc.petshop.api.stock.InventoryCreate.Inventory;
import br.com.wdc.petshop.api.supplier.PurchaseOrderCreate;
import br.com.wdc.petshop.api.supplier.PurchaseOrderCreate.NewOrder;
import br.com.wdc.petshop.api.supplier.SupplierStructs.OrderItemFields;
import br.com.wdc.petshop.presentation.presenter.account.signin.SignInScope;
import org.junit.After;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

/**
 * How many SQL statements an action runs over the seeded database: a read of many rows makes one query, not one per row
 * (the repositories' projections reach the related rows and the derived counts in the same query; a read by keys asks
 * them at once).
 */
public class QueriesTest {

    /** The unit the writes go to: its stock, its register. */
    private static final long UNIT = 4L;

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

    /** The statements of {@code work}, printed for the record, and held to {@code most}. */
    private static <T> T atMost(String what, int most, Supplier<T> work) {
        var counted = Statements.of(work);
        System.out.println("QUERIES " + what + " = " + counted.statements());
        assertTrue(what + ": " + counted.statements() + " statements, at most " + most, counted.statements() <= most);
        return counted.value();
    }

    // :: A: the projections

    @Test
    public void theBreedsAndTheSpecies_withTheirCounts() {
        var ana = as("ana");
        var breeds = atMost("breeds", 1, () -> ana.run(new BreedQuery())
                .breeds());
        assertTrue(breeds.size() > 100);
        atMost("species", 1, () -> ana.run(new SpeciesQuery())
                .species());
        atMost("dashboard", 13, () -> ana.run(new DashboardGet())
                .dashboard());
    }

    // :: B: by keys

    @Test
    public void theWritesOfManyLines() {
        var ana = as("ana");
        var stocked = ana.run(new ProductQuery()
                .withUnitId(UNIT)
                .withActive(true)
                .withSize(30))
                .page()
                .items()
                .stream()
                .filter(row -> row.stock() > 2 && row.price() > 1000)
                .toList();
        assertTrue(stocked.size() >= 10);
        // the same quantities: the inventory reads them all and moves none
        atMost("inventory of " + stocked.size(), 2, () -> ana.run(new InventoryCreate().withInventory(new Inventory(
                UNIT, stocked.stream()
                        .map(row -> new Count(row.id(), row.stock()))
                        .toList())))
                .result());

        var sale = ana.run(new SaleCreate().withSale(new NewSale(UNIT, null)))
                .sale()
                .sale();
        var items = stocked.subList(0, 5)
                .stream()
                .map(row -> new SaleItemInput(SaleItemKind.PRODUCT, row.id(), 1, null, null))
                .toList();
        var total = atMost("sale of 5 items", 7, () -> ana.run(new SaleUpdate()
                .withSaleId(sale.id())
                .withChanges(new SaleChanges(null, items, null)))
                .sale())
                        .sale()
                        .total();
        if (ana.run(new CashRegisterQuery()
                .withUnitId(UNIT)
                .withDate(java.time.LocalDate.now()
                        .toString()))
                .registers()
                .isEmpty()) {
            ana.run(new CashRegisterCreate().withRegister(new NewRegister(UNIT, 10_000)));
        }
        atMost("payment of 5 items", 33, () -> ana.run(new PaymentAuthorize()
                .withSaleId(sale.id())
                .withPayments(new Payments(List.of(new Payment(PaymentMethod.PIX, total, 1)))))
                .sale());

        var supplierId = stocked.get(0)
                .supplierId();
        var ofSupplier = ana.run(new ProductQuery()
                .withSupplierId(supplierId)
                .withActive(true)
                .withSize(5))
                .page()
                .items();
        atMost("purchase order of " + ofSupplier.size() + " items", 7, () -> ana.run(new PurchaseOrderCreate()
                .withSupplierId(supplierId)
                .withOrder(new NewOrder(UNIT, ofSupplier.stream()
                        .map(row -> new OrderItemFields(row.id(), 6, null))
                        .toList())))
                .order());

        var services = ana.run(new ServiceQuery())
                .services();
        atMost("price table of " + services.size() + " services", 2, () -> ana.run(new ServicePriceUpdate()
                .withTable(new PriceTable(services.stream()
                        .map(row -> new ServicePrices(row.id(), row.prices(), null))
                        .toList())))
                .services());

        var categories = ana.run(new CategoryQuery())
                .categories();
        atMost("category model of " + categories.size(), 3, () -> ana.run(new CategoryUpdate().withModel(
                new CategoryModel(categories.stream()
                        .map(row -> new CategoryFields(row.id(), row.parentId(), row.name(), row.attributes(), row
                                .relations()))
                        .toList())))
                .categories());
    }

    // :: C: the facets

    @Test
    public void theFacets() {
        var ana = as("ana");
        atMost("customer facets", 2, () -> ana.run(new CustomerFacetsGet())
                .facets());
        atMost("pet facets", 2, () -> ana.run(new PetFacetsGet())
                .facets());
        atMost("product facets", 4, () -> ana.run(new ProductFacetsGet())
                .facets());
        atMost("state report", 4, () -> ana.run(new StateReportGet())
                .states());
    }
}
