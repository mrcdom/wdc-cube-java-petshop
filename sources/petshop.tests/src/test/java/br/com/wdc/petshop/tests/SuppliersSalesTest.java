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
import br.com.wdc.framework.cube.ConfirmScope;
import br.com.wdc.petshop.api.sale.SaleStructs.PaymentMethod;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleSort;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleStatus;
import br.com.wdc.petshop.api.supplier.SupplierStructs.PurchaseOrderStatus;
import br.com.wdc.petshop.presentation.component.productpicker.ProductPickerScope;
import br.com.wdc.petshop.presentation.presenter.account.signin.SignInScope;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedScope;
import br.com.wdc.petshop.presentation.presenter.restricted.sales.SalesKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.sales.SalesPresenter;
import br.com.wdc.petshop.presentation.presenter.restricted.sales.SalesScope;
import br.com.wdc.petshop.presentation.presenter.restricted.sales.detail.SaleDetailKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.sales.detail.SaleDetailScope;
import br.com.wdc.petshop.presentation.presenter.restricted.suppliers.detail.SupplierDetailKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.suppliers.detail.SupplierDetailScope;
import br.com.wdc.petshop.presentation.presenter.restricted.suppliers.detail.order.SupplierOrderKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.suppliers.detail.order.SupplierOrderScope;
import br.com.wdc.petshop.presentation.presenter.restricted.suppliers.list.SupplierListKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.suppliers.list.SupplierListPresenter;
import br.com.wdc.petshop.presentation.presenter.restricted.suppliers.list.SupplierListScope;
import org.junit.After;
import org.junit.AfterClass;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

/** The suppliers' and the sales' sections, on a test host over a server of their own. */
public class SuppliersSalesTest {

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

    // :: Suppliers

    @Test
    public void theSuppliers_searchAndOpen_andTheRecordGoesBack_toTheListAsItWas() {
        signIn("ana");
        this.app.flip("suppliers");
        assertSame(SupplierListKeys.PLACE, this.app.lastPlace());
        var list = suppliers();
        assertEquals(SupplierListPresenter.PAGE_SIZE, list.rows.get()
                .size());
        assertTrue(list.total.get() > SupplierListPresenter.PAGE_SIZE);

        list.onPage.run(2);
        assertEquals("suppliers-list?fo-page=2", address());
        var row = list.rows.get()
                .get(0);
        list.onSearch.run("  " + row.cnpj + " ");
        assertEquals("suppliers-list?fo-q=" + row.cnpj, address());
        assertEquals(List.of(row), list.rows.get());

        list.onOpen.run(row.id);
        assertSame(SupplierDetailKeys.PLACE, this.app.lastPlace());
        assertEquals("suppliers-detail?fo-q=" + row.cnpj + "&ff-supplier=" + row.id, address());
        var detail = supplier();
        assertEquals(row.name, detail.title.get());
        assertEquals(row.cnpj, detail.cnpj.get());
        assertEquals(row.productCount, detail.productCount.get());
        assertFalse(detail.orders.get()
                .isEmpty());
        assertFalse("it has products", detail.canDelete.get());
        assertFalse("nothing changed", detail.canSave.get());

        detail.name.input(row.name + " X");
        assertTrue(detail.dirty.get());
        detail.onDiscard.run();
        assertEquals(row.name, detail.name.get());
        assertFalse(detail.dirty.get());

        detail.onBack.run();
        assertSame(SupplierListKeys.PLACE, this.app.lastPlace());
        assertEquals("suppliers-list?fo-q=" + row.cnpj, address());
    }

    @Test
    public void aNewSupplier_isMarkedSaved_andDeleted() {
        signIn("ana");
        this.app.flip("suppliers");
        suppliers().onNew.run();
        assertEquals("suppliers-detail", address());
        var detail = supplier();
        assertEquals("7", detail.leadDays.get());
        assertTrue(detail.canSave.get());

        detail.onSave.run();
        assertNotNull("the name is missing", detail.name.error.get());
        assertNotNull(detail.notice.get());
        assertNull(detail.supplier.get());

        detail.name.input("Distribuidora Teste");
        detail.cnpj.input("11.222.333/0001-82");
        assertNotNull("the check digits are wrong", detail.cnpj.error.get());
        detail.cnpj.input("11.222.333/0001-81");
        assertEquals("cleaned: digits only", "11222333000181", detail.cnpj.get());
        assertNull(detail.cnpj.error.get());
        detail.onAddContact.run();
        assertNotNull("a contact needs a name", detail.contactsError.get());
        var key = detail.contacts.get()
                .get(0).key;
        detail.onEditContact.run(key, "name", " Rita ");
        detail.onEditContact.run(key, "phone", "(11) 98888-7777");
        assertEquals("Rita", detail.contacts.get()
                .get(0).name);
        assertEquals("11988887777", detail.contacts.get()
                .get(0).phone);
        assertNull(detail.contactsError.get());

        var entries = this.app.host.history()
                .entries()
                .size();
        detail.onSave.run();
        var id = detail.supplier.get();
        assertNotNull("saved", id);
        assertEquals("suppliers-detail?ff-supplier=" + id, address());
        assertEquals("written over the empty form's entry", entries, this.app.host.history()
                .entries()
                .size());
        assertEquals("Distribuidora Teste", detail.title.get());
        assertFalse(detail.dirty.get());
        assertTrue("no products, no orders", detail.canDelete.get());

        detail.onDelete.run();
        assertSame(SupplierListKeys.PLACE, this.app.lastPlace());
        assertTrue(suppliers().rows.get()
                .stream()
                .noneMatch(row -> row.id.equals(id)));
    }

    @Test
    public void aPurchaseOrder_isDrafted_sent_andReceived_inADialogOverTheRecord() {
        signIn("ana");
        this.app.flip("suppliers-detail?ff-supplier=1");
        var detail = supplier();
        var orders = detail.orders.get()
                .size();
        detail.onNewOrder.run();
        assertSame(SupplierOrderKeys.PLACE, this.app.lastPlace());
        var dialog = order();
        assertEquals(detail.title.get(), dialog.supplierName.get());
        assertEquals(PurchaseOrderStatus.DRAFT, dialog.status.get());
        assertFalse("no items", dialog.canSave.get());

        var picker = (ProductPickerScope) dialog.picker.get();
        picker.onSearch.run("");
        assertFalse(picker.options.get()
                .isEmpty());
        var product = picker.options.get()
                .get(0);
        picker.onPick.run(product.id);
        assertEquals(product.id, dialog.pickedId.get());
        dialog.quantity.input("3");
        assertTrue(dialog.canAdd.get());
        dialog.onAddItem.run();
        dialog.onAddItem.run(); // nothing chosen any more
        assertEquals(1, dialog.items.get()
                .size());
        assertEquals(Integer.valueOf(3), dialog.items.get()
                .get(0).quantity);
        dialog.onSetQuantity.run(product.id, 5);
        assertEquals(Integer.valueOf(5), dialog.items.get()
                .get(0).quantity);

        dialog.onSave.run();
        var orderId = dialog.order.get();
        assertNotNull(orderId);
        assertEquals("suppliers-order?ff-supplier=1&fp-order=" + orderId, address());
        assertEquals("the record was told", orders + 1, detail.orders.get()
                .size());
        assertEquals(orderId, detail.orders.get()
                .get(0).id);

        dialog.onSend.run();
        assertEquals(PurchaseOrderStatus.SENT, dialog.status.get());
        assertFalse(dialog.editable.get());
        assertTrue(dialog.canReceive.get());
        dialog.onReceive.run();
        assertEquals(PurchaseOrderStatus.RECEIVED, dialog.status.get());
        assertFalse(dialog.canReceive.get());
        assertEquals(PurchaseOrderStatus.RECEIVED, detail.orders.get()
                .get(0).status);

        dialog.onClose.run();
        assertSame(SupplierDetailKeys.PLACE, this.app.lastPlace());
        assertNull(this.app.getRootScope().modal.get());
    }

    // :: Sales

    @Test
    public void theSales_ofTheUnit_filterSortAndPage_andTheirSellers_areTheUnits() {
        signIn("elisa");
        this.app.flip("sales");
        assertSame(SalesKeys.PLACE, this.app.lastPlace());
        var sales = sales();
        assertEquals(SalesPresenter.PAGE_SIZE, sales.rows.get()
                .size());
        assertTrue(sales.sum.get() > 0);
        assertEquals(List.of(SortTerm.desc(SaleSort.AT)), sales.sort.get());
        var rows = sales.rows.get();
        for (var i = 1; i < rows.size(); i++) {
            assertTrue("the most recent first", rows.get(i - 1).at.compareTo(rows.get(i).at) >= 0);
        }
        assertFalse(sales.sellers.get()
                .isEmpty());

        sales.onMethod.run(PaymentMethod.PIX);
        assertEquals("sales?vd-method=pix", address());
        assertTrue(sales.rows.get()
                .stream()
                .allMatch(sale -> sale.methods.contains(PaymentMethod.PIX)));
        sales.onSort.run(List.of(SortTerm.desc(SaleSort.TOTAL)));
        sales.onPage.run(2);
        assertEquals("sales?vd-method=pix&vd-page=2&vd-sort=total%3Adesc", address());
        var page2 = sales.rows.get();
        for (var i = 1; i < page2.size(); i++) {
            assertTrue(page2.get(i - 1).total >= page2.get(i).total);
        }
        sales.onSort.run(List.of(SortTerm.desc(SaleSort.AT)));
        assertEquals("the default order stays out of the address", "sales?vd-method=pix", address());

        var seller = sales.sellers.get()
                .get(0);
        sales.onSeller.run(seller.id);
        assertTrue(sales.rows.get()
                .stream()
                .allMatch(sale -> sale.sellerName.equals(seller.name)));
        sales.onSeller.run(999_999L);
        assertTrue("one not of the unit is ignored", address().contains("vd-seller=" + seller.id));
    }

    @Test
    public void theExport_buildsTheCsvOfEveryPage() throws Exception {
        signIn("elisa");
        this.app.flip("sales?vd-period=30d");
        var sales = sales();
        this.app.host.hold();
        sales.onExport.run();
        assertTrue(sales.exporting.get());
        this.app.host.runAllHeld();
        assertFalse(sales.exporting.get());
        var file = sales.export.get();
        assertNotNull(file);
        assertEquals("sales-30d.csv", file.name());
        var text = new String(file.content(), StandardCharsets.UTF_8);
        assertTrue(text.startsWith("﻿Number;Date;Store;Seller;Customer;Items;Methods;Status;Total (R$)\r\n"));
        assertEquals("a header and a line per sale", sales.total.get() + 1, text.split("\r\n").length);
        assertNotNull(sales.exportNote.get());
    }

    @Test
    public void aSale_opensInADialog_showsItsReceipt_andAManagerRefundsIt() throws Exception {
        signIn("bruno");
        this.app.flip("sales?vd-period=30d");
        var paid = sales().rows.get()
                .stream()
                .filter(sale -> sale.status == SaleStatus.PAID)
                .findFirst()
                .orElseThrow();
        sales().onOpen.run(paid.id);
        assertSame(SaleDetailKeys.PLACE, this.app.lastPlace());
        var dialog = sale();
        assertEquals(paid.total, dialog.total.get());
        assertFalse(dialog.items.get()
                .isEmpty());
        assertFalse("a receptionist does not refund", dialog.canCancel.get());
        this.app.host.hold();
        dialog.onShowReceipt.run();
        assertTrue(dialog.loadingReceipt.get());
        this.app.host.runAllHeld();
        assertFalse(dialog.loadingReceipt.get());
        assertTrue(dialog.receiptHtml.get()
                .startsWith("<!doctype html>"));
        dialog.onHideReceipt.run();
        assertNull(dialog.receiptHtml.get());
        dialog.onClose.run();
        assertNull(this.app.getRootScope().modal.get());

        this.app.release();
        this.app = new PetshopTestApplication();
        signIn("ana");
        this.app.flip("sales?vd-period=30d");
        sales().onOpen.run(paid.id);
        dialog = sale();
        assertTrue(dialog.canCancel.get());
        // cancelling asks first: no, or closing the question, leaves the sale as it is
        dialog.onCancel.run();
        question().onNo.run();
        assertEquals(SaleStatus.PAID, dialog.status.get());
        assertTrue(dialog.canCancel.get());
        dialog.onCancel.run();
        question().onYes.run();
        assertEquals(SaleStatus.CANCELLED, dialog.status.get());
        assertFalse(dialog.canCancel.get());
        assertEquals("the list was told", SaleStatus.CANCELLED, sales().rows.get()
                .stream()
                .filter(sale -> sale.id.equals(paid.id))
                .findFirst()
                .orElseThrow().status);
    }

    // :: Helpers

    private ConfirmScope<?> question() {
        var question = (ConfirmScope<?>) this.app.getRootScope().dialog.get();
        assertNotNull("a question is asked", question);
        return question;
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

    private SupplierListScope suppliers() {
        return (SupplierListScope) shell().content.get();
    }

    private SupplierDetailScope supplier() {
        return (SupplierDetailScope) shell().content.get();
    }

    private SupplierOrderScope order() {
        return (SupplierOrderScope) this.app.getRootScope().modal.get();
    }

    private SalesScope sales() {
        return (SalesScope) shell().content.get();
    }

    private SaleDetailScope sale() {
        return (SaleDetailScope) this.app.getRootScope().modal.get();
    }
}
