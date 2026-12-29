package br.com.wdc.petshop.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.List;

import br.com.wdc.framework.commons.lang.SortTerm;
import br.com.wdc.framework.cube.UndoProbe;
import br.com.wdc.petshop.api.customer.CustomerQuery;
import br.com.wdc.petshop.api.customer.CustomerStructs.CustomerSituation;
import br.com.wdc.petshop.api.customer.CustomerStructs.CustomerSort;
import br.com.wdc.petshop.presentation.presenter.account.signin.SignInScope;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedScope;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.detail.CustomerDetailKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.detail.CustomerDetailScope;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.detail.CustomerDetailTab;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.detail.CustomerHistoryTabScope;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.detail.CustomerPetsTabScope;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.detail.delete.CustomerDeleteKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.detail.delete.CustomerDeleteScope;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.form.CustomerFormScope;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.list.CustomerListKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.list.CustomerListPresenter;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.list.CustomerListScope;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.list.newcustomer.CustomerNewKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.list.newcustomer.CustomerNewScope;
import br.com.wdc.petshop.presentation.presenter.restricted.dashboard.DashboardKeys;
import org.junit.After;
import org.junit.AfterClass;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

/** The customers' section on a test host over a server of its own: the list, the registration, the record. */
public class CustomersTest {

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

    // :: The list

    @Test
    public void theSection_opensTheList_andWhoMayNotEnter_goesToTheirLanding() {
        signIn("bruno");
        this.app.flip("customers");
        assertSame(CustomerListKeys.PLACE, this.app.lastPlace());
        assertEquals("customers-list", address());
        var list = list();
        assertEquals(CustomerListPresenter.PAGE_SIZE, list.rows.get()
                .size());
        assertTrue(list.total.get() > CustomerListPresenter.PAGE_SIZE);
        assertTrue(list.canCreate.get());
        assertEquals(List.of(CustomerSituation.ACTIVE, CustomerSituation.INACTIVE, CustomerSituation.DEBTOR),
                list.situationCounts.get()
                        .stream()
                        .map(each -> each.situation)
                        .toList());
        assertEquals("every unit, with its count", 4, list.units.get()
                .size());

        this.app.release();
        this.app = new PetshopTestApplication();
        signIn("davi");
        this.app.flip("customers-list");
        assertFalse("a groomer does not enter", this.app.lastPlace()
                .getName()
                .startsWith("customers"));
    }

    @Test
    public void theFilters_theOrderAndThePage_goToTheAddress_andComeBackFromIt() {
        signIn("ana");
        new CustomerListKeys(this.app).flip();
        var list = list();
        list.onSituation.run(CustomerSituation.DEBTOR);
        assertEquals("customers-list?cl-situation=debtor", address());
        assertTrue(list.rows.get()
                .stream()
                .allMatch(row -> row.situation == CustomerSituation.DEBTOR));
        var debtors = list.total.get();
        assertEquals("the situation's count is the list's", debtors, list.situationCounts.get()
                .stream()
                .filter(each -> each.situation == CustomerSituation.DEBTOR)
                .findFirst()
                .orElseThrow().count);

        list.onSituation.run(null);
        list.onSort.run(List.of(SortTerm.asc(CustomerSort.BALANCE), SortTerm.desc(CustomerSort.BALANCE)));
        assertEquals("a field once", List.of(SortTerm.asc(CustomerSort.BALANCE)), list.sort.get());
        var rows = list.rows.get();
        for (var i = 1; i < rows.size(); i++) {
            assertTrue(rows.get(i - 1).balance <= rows.get(i).balance);
        }
        list.onPage.run(3);
        assertEquals(Integer.valueOf(3), list.page.get());
        assertEquals("customers-list?cl-page=3&cl-sort=balance", address());
        list.onSort.run(List.of(SortTerm.desc(CustomerSort.NAME)));
        assertEquals("a new order, from the first page", Integer.valueOf(1), list.page.get());

        list.onSearch.run("  silva ");
        assertEquals("silva", list.search.get());
        assertTrue(list.rows.get()
                .stream()
                .allMatch(row -> row.name.toLowerCase()
                        .contains("silva") || row.email.contains("silva")));
        list.onClearFilters.run();
        assertEquals("", list.search.get());
        assertEquals("the order stays", List.of(SortTerm.desc(CustomerSort.NAME)), list.sort.get());

        this.app.flip("customers-list?cl-unit=2&cl-page=2&cl-sort=petCount:desc");
        list = list();
        assertEquals(Long.valueOf(2), list.unit.get());
        assertEquals(Integer.valueOf(2), list.page.get());
        assertTrue(list.rows.get()
                .stream()
                .allMatch(row -> row.unitName.equals("Campinas")));
    }

    @Test
    public void aPagePastTheLast_isSetRight_inPlace() {
        signIn("ana");
        this.app.flip("customers-list?cl-situation=debtor&cl-page=9999");
        var list = list();
        var last = (list.total.get() + CustomerListPresenter.PAGE_SIZE - 1) / CustomerListPresenter.PAGE_SIZE;
        assertEquals(Integer.valueOf(last), list.page.get());
        assertEquals("customers-list?cl-situation=debtor&cl-page=" + last, address());
    }

    // :: The record

    @Test
    public void aRow_opensItsRecord_atOnce_andBack_findsTheListAsItWas() {
        signIn("bruno");
        this.app.flip("customers-list?cl-situation=active&cl-page=2");
        var row = list().rows.get()
                .get(3);
        var entries = this.app.host.history()
                .entries()
                .size();

        list().onOpen.run(row.id);
        assertSame(CustomerDetailKeys.PLACE, this.app.lastPlace());
        assertEquals("customers-detail?cl-situation=active&cl-page=2&cf-customer=" + row.id, address());
        var detail = detail();
        assertEquals(row.name, detail.card.get().name);
        assertEquals(CustomerDetailTab.DATA, detail.tab.get());
        var data = (CustomerFormScope) detail.tabBody.get();
        assertEquals(row.name, data.name.get());
        assertFalse("a receptionist changes customers", data.readOnly.get());
        assertTrue(detail.canDelete.get());

        detail.onSelectTab.run(CustomerDetailTab.PETS);
        assertEquals("customers-detail?cl-situation=active&cl-page=2&cf-customer=" + row.id + "&cf-tab=pets",
                address());
        assertEquals("a tab makes no entry of its own", entries + 1, this.app.host.history()
                .entries()
                .size());
        var pets = (CustomerPetsTabScope) detail.tabBody.get();
        assertEquals(row.petCount.intValue(), pets.pets.get()
                .size());

        detail.onSelectTab.run(CustomerDetailTab.HISTORY);
        var history = (CustomerHistoryTabScope) detail.tabBody.get();
        assertNotNull(history.events.get());
        detail.onSelectTab.run(CustomerDetailTab.DATA);
        assertSame("a tab is kept", data, detail.tabBody.get());

        detail.onBack.run();
        assertSame(CustomerListKeys.PLACE, this.app.lastPlace());
        assertEquals("customers-list?cl-situation=active&cl-page=2", address());
        assertEquals(Integer.valueOf(2), list().page.get());
    }

    @Test
    public void anAddressOpenedAsItIs_bringsTheCustomer_orSaysItIsMissing() {
        signIn("carla");
        this.app.flip("customers-detail?cf-customer=1&cf-tab=history");
        var detail = detail();
        assertEquals(Long.valueOf(1), detail.card.get().id);
        assertEquals(CustomerDetailTab.HISTORY, detail.tab.get());
        assertFalse("a veterinarian does not delete", detail.canDelete.get());
        detail.onSelectTab.run(CustomerDetailTab.DATA);
        assertTrue("nor change", ((CustomerFormScope) detail.tabBody.get()).readOnly.get());

        this.app.flip("customers-detail?cf-customer=999999");
        assertNull(detail().card.get());
        assertEquals("customers.detail.notFound", detail().error.message().key());
    }

    @Test
    public void theDataTab_savesInPlace_andTheHeaderFollows() {
        signIn("bruno");
        var customer = this.app.actions()
                .run(new CustomerQuery().withSize(1))
                .page()
                .items()
                .get(0);
        new CustomerDetailKeys(this.app).withCustomer(customer.id())
                .flip();
        var detail = detail();
        var data = (CustomerFormScope) detail.tabBody.get();
        data.name.input(customer.name() + " Jr.");
        assertTrue(data.dirty.get());
        data.onSave.run();
        assertEquals(0, data.error.code());
        assertFalse(data.dirty.get());
        assertEquals(customer.name() + " Jr.", detail.card.get().name);

        data.cpf.input("111.111.111-11");
        assertEquals("only the digits stay", "11111111111", data.cpf.get());
        data.onSave.run();
        assertNotNull("the form marks it", data.cpf.error.get());
        data.onCancel.run();
        assertEquals(customer.cpf(), data.cpf.get());

        data.name.input(customer.name());
        data.onSave.run();
        assertEquals(customer.name(), detail.card.get().name);
    }

    // :: The registration and the deletion

    @Test
    public void aNewCustomer_isRegisteredInADialog_andTheirRecordOpensOnThePets() {
        signIn("bruno");
        this.app.flip("customers-list?cl-situation=inactive");
        var listEntry = this.app.host.history()
                .currentIndex();
        var list = list();
        list.onNew.run();
        assertSame(CustomerNewKeys.PLACE, this.app.lastPlace());
        var dialog = (CustomerNewScope) this.app.getRootScope().modal.get();
        assertNotNull(dialog);
        assertSame("the list stays behind", list, shell().content.get());
        var form = (CustomerFormScope) dialog.form.get();
        assertEquals("the shell's unit", Long.valueOf(1), form.unitId.get());

        dialog.onClose.run();
        assertNull(this.app.getRootScope().modal.get());
        assertEquals("customers-list?cl-situation=inactive", address());

        list.onNew.run();
        dialog = (CustomerNewScope) this.app.getRootScope().modal.get();
        form = (CustomerFormScope) dialog.form.get();
        form.onSave.run();
        assertNotNull("the empty name is marked", form.name.error.get());
        assertNotNull(this.app.getRootScope().modal.get());

        var taken = this.app.actions()
                .run(new CustomerQuery().withSize(1))
                .page()
                .items()
                .get(0)
                .cpf();
        form.name.input("Registrada Agora");
        form.cpf.input(taken);
        form.phone.input("(11) 98765-4321");
        form.onSave.run();
        assertEquals("apiError.customer.cpfTaken", form.error.message().key());

        form.cpf.input("529.982.247-25");
        form.onSave.run();
        assertSame(CustomerDetailKeys.PLACE, this.app.lastPlace());
        assertNull(this.app.getRootScope().modal.get());
        var detail = detail();
        assertEquals("Registrada Agora", detail.card.get().name);
        assertEquals(CustomerDetailTab.PETS, detail.tab.get());

        // and they go, with nothing on record
        detail.onDelete.run();
        assertSame(CustomerDeleteKeys.PLACE, this.app.lastPlace());
        var delete = (CustomerDeleteScope) this.app.getRootScope().modal.get();
        assertEquals("customers.delete.question", delete.question.get().key());
        delete.onClose.run();
        assertSame(CustomerDetailKeys.PLACE, this.app.lastPlace());
        assertNull(this.app.getRootScope().modal.get());

        detail.onDelete.run();
        ((CustomerDeleteScope) this.app.getRootScope().modal.get()).onConfirm.run();
        assertSame(CustomerListKeys.PLACE, this.app.lastPlace());
        assertNull(this.app.getRootScope().modal.get());
        assertEquals("the record's entries are gone: back on the list's own", listEntry, this.app.host.history()
                .currentIndex());
        assertEquals("customers-list?cl-situation=inactive", address());
        assertTrue(list().rows.get()
                .stream()
                .noneMatch(row -> row.name.equals("Registrada Agora")));
    }

    @Test
    public void aCustomerWithVisits_isNotDeleted_andTheDialogSaysWhy() {
        signIn("ana");
        var withPets = this.app.actions()
                .run(new CustomerQuery()
                        .withSort(List.of(SortTerm.desc(CustomerSort.PET_COUNT)))
                        .withSize(1))
                .page()
                .items()
                .get(0);
        this.app.flip("customers-delete?cf-customer=" + withPets.id());
        var delete = (CustomerDeleteScope) this.app.getRootScope().modal.get();
        assertEquals("named once the customer comes", withPets.name(), delete.question.get().args().get("who"));
        delete.onConfirm.run();
        assertEquals("apiError.customer.customerInUse", delete.error.message().key());
        assertSame(CustomerDeleteKeys.PLACE, this.app.lastPlace());

        new DashboardKeys(this.app).flip();
        assertNull("leaving takes the dialog away", this.app.getRootScope().modal.get());
    }

    @Test
    public void theTrips_areUndoable() {
        var probe = UndoProbe.install(this.app);
        signIn("ana");
        this.app.flip("customers-list?cl-situation=debtor");
        list().onOpen.run(list().rows.get()
                .get(0).id);
        detail().onSelectTab.run(CustomerDetailTab.HISTORY);
        detail().onDelete.run();
        ((CustomerDeleteScope) this.app.getRootScope().modal.get()).onClose.run();
        detail().onBack.run();
        list().onNew.run();
        ((CustomerNewScope) this.app.getRootScope().modal.get()).onClose.run();
        probe.assertUndoable();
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

    private CustomerListScope list() {
        return (CustomerListScope) shell().content.get();
    }

    private CustomerDetailScope detail() {
        return (CustomerDetailScope) shell().content.get();
    }
}
