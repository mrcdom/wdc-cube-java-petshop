package br.com.wdc.petshop.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import java.util.List;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.petshop.presentation.presenter.account.signin.SignInScope;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedScope;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.detail.CustomerDetailScope;
import br.com.wdc.petshop.presentation.presenter.restricted.customers.list.CustomerListScope;
import org.junit.After;
import org.junit.AfterClass;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

/**
 * A navigation that fails leaves every screen as it was (framework ADRs 0037, 0039, 0167): what a presenter that stays
 * on the path changes in {@code applyParameters} is a prop, its scope's or its own ({@code state}), never a plain field.
 * Each trip here goes to a screen on show, at another address, so its presenter is reused.
 */
public class FailedNavigationTest {

    /** What each trip starts from, and where it goes: the same place, with another record, filter, tab or unit. */
    private static final List<List<String>> TRIPS = List.of(
            List.of("dashboard", "dashboard?pn-period=7d", "dashboard?lj-unit=2"),
            List.of("schedule?ag-view=week", "schedule?ag-date=2026-03-02", "schedule?lj-unit=2"),
            List.of("schedule-visit?at-visit=1", "schedule-visit?at-visit=2"),
            List.of("schedule-new?an-step=2&an-customer=1", "schedule-new?an-step=2&an-customer=2"),
            List.of("customers-list", "customers-list?cl-situation=debtor", "customers-list?cl-page=2"),
            List.of("customers-detail?cf-customer=1", "customers-detail?cf-customer=2",
                    "customers-detail?cf-customer=2&cf-tab=history", "customers-detail"),
            List.of("customers-delete?cf-customer=1", "customers-delete?cf-customer=2"),
            List.of("pets-list", "pets-list?pe-species=cat"),
            List.of("pets-detail?pf-pet=5&pf-tab=vaccines", "pets-detail?pf-pet=6&pf-tab=vaccines",
                    "pets-detail?pf-pet=6&pf-tab=medicalNotes", "pets-detail?pf-pet=7&pf-tab=pedigree"),
            List.of("pos", "pos?pv-sale=1", "pos?pv-sale=2", "pos"),
            List.of("pos-payment?pv-sale=999998", "pos-payment?pv-sale=999999"),
            List.of("pos-receipt?pz-sale=1", "pos-receipt?pz-sale=2"),
            List.of("sales", "sales?vd-method=pix"),
            List.of("sales-detail?vt-sale=1", "sales-detail?vt-sale=2"),
            List.of("cash", "cash?cx-date=2026-03-02", "cash?lj-unit=2"),
            List.of("products-list", "products-list?pr-stock=ok"),
            List.of("products-detail?pd-product=1", "products-detail?pd-product=2", "products-detail"),
            List.of("stock", "stock?es-alerts=1", "stock?lj-unit=2"),
            List.of("stock-count?ei-category=1", "stock-count?ei-category=2", "stock-count?lj-unit=2"),
            List.of("stock-movement?em-product=1", "stock-movement?em-product=2", "stock-movement?lj-unit=2"),
            List.of("suppliers-list", "suppliers-list?fo-page=2"),
            List.of("suppliers-detail?ff-supplier=1", "suppliers-detail?ff-supplier=2", "suppliers-detail"),
            List.of("suppliers-order?ff-supplier=1", "suppliers-order?ff-supplier=2",
                    "suppliers-order?ff-supplier=2&lj-unit=2"),
            List.of("campaigns", "campaigns?cm-status=sent"),
            List.of("campaigns-editor?ed-campaign=1", "campaigns-editor?ed-campaign=2", "campaigns-editor"),
            List.of("reports", "reports?re-period=7d", "reports?re-tab=basket", "reports?re-tab=basket&re-product=1",
                    "reports?re-tab=units", "reports?re-tab=units&re-period=90d", "reports?lj-unit=2"),
            List.of("settings", "settings?lj-unit=2", "settings?cg-section=users", "settings?cg-section=hours"),
            List.of("settings-user?us-user=1", "settings-user?us-user=2", "settings-user"));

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
        this.app.host.startAt("");
        ((SignInScope) this.app.content()).onSignIn.run("ana", "petshop");
    }

    @After
    public void stop() {
        this.app.release();
    }

    @Test
    public void everyScreen_atAnotherAddress_comesBackAsItWas() {
        for (var trip : TRIPS) {
            this.app.flip(trip.get(0));
            var place = this.app.lastPlace();
            assertEquals(placeIn(trip.get(0)), place.getName());
            for (var address : trip.subList(1, trip.size())) {
                this.app.flip(address);
                assertEquals("the same screen", place, this.app.lastPlace());
            }
        }
        this.app.probe.assertUndoable();
    }

    /** The record that did not open is read the next time, not taken for the one at hand. */
    @Test
    public void aRecordThatFailedToOpen_isReadTheNextTime() {
        this.app.flip("customers-detail?cf-customer=1");
        var first = customer().card.get().name;

        failsToOpen("customers-detail?cf-customer=2");
        assertEquals(Long.valueOf(1), customer().customer.get());
        assertEquals(first, customer().card.get().name);

        this.app.flip("customers-detail?cf-customer=2");
        assertEquals(Long.valueOf(2), customer().customer.get());
        assertNotEquals("the second customer's header, not the first's", first, customer().card.get().name);
    }

    /** A page on its way when another trip fails still comes (framework ADR 0168): the list does not stay loading. */
    @Test
    public void aPageOnItsWay_whenATripFails_stillComes() throws Exception {
        this.app.flip("customers-list?cl-page=2");
        var secondPage = firstCustomer();
        this.app.flip("customers-list");
        assertNotEquals(secondPage, firstCustomer());

        this.app.host.hold();
        this.app.flip("customers-list?cl-page=2");
        assertTrue(list().loading.get());
        failsToOpen("customers-list?cl-page=3");
        this.app.host.runAllHeld();

        assertEquals(Integer.valueOf(2), list().page.get());
        assertFalse(list().loading.get());
        assertEquals("the second page's rows, not the first's", secondPage, firstCustomer());
    }

    // :: Helpers

    private static String placeIn(String address) {
        return address.split("\\?")[0];
    }

    /** The navigation to {@code address} runs whole and fails at its last moment: the probe's trial, with none after. */
    private void failsToOpen(String address) {
        var intent = CubeIntent.parse(address);
        intent.setPlace(this.app.placeOf(placeIn(address)));
        this.app.probe.beforeNavigation(this.app, intent.getPlace(), intent);
    }

    private CustomerDetailScope customer() {
        var shell = (RestrictedScope) this.app.content();
        return (CustomerDetailScope) shell.content.get();
    }

    private CustomerListScope list() {
        var shell = (RestrictedScope) this.app.content();
        return (CustomerListScope) shell.content.get();
    }

    private Long firstCustomer() {
        return list().rows.get()
                .get(0).id;
    }
}
