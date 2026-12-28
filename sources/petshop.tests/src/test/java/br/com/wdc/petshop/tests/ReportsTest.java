package br.com.wdc.petshop.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import br.com.wdc.petshop.presentation.component.periodpicker.Period;
import br.com.wdc.petshop.presentation.component.periodpicker.PeriodPickerScope;
import br.com.wdc.petshop.presentation.presenter.account.signin.SignInScope;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedScope;
import br.com.wdc.petshop.presentation.presenter.restricted.reports.BasketReportScope;
import br.com.wdc.petshop.presentation.presenter.restricted.reports.MapMetric;
import br.com.wdc.petshop.presentation.presenter.restricted.reports.ReferralsReportScope;
import br.com.wdc.petshop.presentation.presenter.restricted.reports.ReportTab;
import br.com.wdc.petshop.presentation.presenter.restricted.reports.ReportsKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.reports.ReportsScope;
import br.com.wdc.petshop.presentation.presenter.restricted.reports.SalesMetric;
import br.com.wdc.petshop.presentation.presenter.restricted.reports.SalesReportScope;
import br.com.wdc.petshop.presentation.presenter.restricted.reports.ServicesReportScope;
import br.com.wdc.petshop.presentation.presenter.restricted.reports.TreeReportScope;
import br.com.wdc.petshop.presentation.presenter.restricted.reports.UnitsReportScope;
import org.junit.After;
import org.junit.AfterClass;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

/** The reports' screen and its tabs, on a test host over a server of their own. */
public class ReportsTest {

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
        var signIn = (SignInScope) this.app.content();
        signIn.onSignIn.run("ana", "petshop");
    }

    @After
    public void stop() {
        this.app.release();
    }

    @Test
    public void theTabs_theirParameters_andThePeriodInTheAddress() {
        this.app.flip("reports");
        assertSame(ReportsKeys.PLACE, this.app.lastPlace());
        var s = reports();
        var sales = (SalesReportScope) s.body.get();
        assertTrue(sales.ready.get());
        assertEquals(4, sales.units.get()
                .size());
        assertEquals(30, sales.days.get()
                .size());
        assertTrue(sales.total.get() > 0);
        var first = sales.sellers.get()
                .get(0).value;
        sales.onMetric.run(SalesMetric.SALES);
        assertEquals("reports?re-metric=sales", address());
        assertTrue("the count of sales, not the revenue", sales.sellers.get()
                .get(0).value < first);

        // the period: the tab keeps its own parameters
        ((PeriodPickerScope) s.periodPicker.get()).onPick.run(Period.DAYS7);
        assertEquals("reports?re-period=7d&re-metric=sales", address());
        assertEquals(7, sales.days.get()
                .size());

        // another tab: the one leaving takes its parameters along
        s.onSelectTab.run(ReportTab.UNITS);
        assertEquals("reports?re-tab=units&re-period=7d", address());
        var units = (UnitsReportScope) s.body.get();
        assertFalse(units.states.get()
                .isEmpty());
        units.onMetric.run(MapMetric.CUSTOMERS);
        assertEquals("reports?re-tab=units&re-period=7d&re-map=customers", address());

        s.onSelectTab.run(ReportTab.SERVICES);
        var services = (ServicesReportScope) s.body.get();
        assertNotNull(services.revenue.get());
        assertEquals(7, services.categories.get()
                .size());

        for (var kind : new ReportTab[] { ReportTab.PETS, ReportTab.CATALOG, ReportTab.TOP, ReportTab.STOCK }) {
            s.onSelectTab.run(kind);
            var tree = (TreeReportScope) s.body.get();
            assertEquals(kind, tree.kind.get());
            assertTrue(kind.name(), tree.tree.get().value > 0);
        }

        s.onSelectTab.run(ReportTab.REFERRALS);
        var referrals = (ReferralsReportScope) s.body.get();
        assertTrue(referrals.shown.get() <= 70);
        assertTrue(referrals.links.get() > 0);
        assertEquals(5, referrals.top.get()
                .size());

        s.onSelectTab.run(ReportTab.BASKET);
        var basket = (BasketReportScope) s.body.get();
        assertFalse(basket.centerName.get()
                .isEmpty());
        var other = basket.nodes.get()
                .get(1);
        basket.onCenter.run(other.id);
        assertEquals(other.name, basket.centerName.get());
        assertEquals("reports?re-tab=basket&re-period=7d&re-product=" + other.id, address());
    }

    @Test
    public void anAddress_opensTheTabAsItWas() {
        this.app.flip("reports?re-tab=sales&re-period=90d&re-metric=sales");
        var sales = (SalesReportScope) reports().body.get();
        assertEquals(SalesMetric.SALES, sales.metric.get());
        assertEquals(90, sales.days.get()
                .size());
    }

    private ReportsScope reports() {
        return (ReportsScope) ((RestrictedScope) this.app.content()).content.get();
    }

    private String address() {
        return this.app.host.history()
                .current();
    }
}
