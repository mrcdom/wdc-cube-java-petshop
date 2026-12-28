package br.com.wdc.petshop.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.List;

import br.com.wdc.petshop.presentation.component.periodpicker.Period;
import br.com.wdc.petshop.presentation.component.periodpicker.PeriodPickerScope;
import br.com.wdc.petshop.presentation.presenter.account.signin.SignInScope;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedScope;
import br.com.wdc.petshop.presentation.presenter.restricted.dashboard.AlertsCardScope;
import br.com.wdc.petshop.presentation.presenter.restricted.dashboard.DashboardCardKind;
import br.com.wdc.petshop.presentation.presenter.restricted.dashboard.DashboardKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.dashboard.DashboardScope;
import br.com.wdc.petshop.presentation.presenter.restricted.dashboard.GoalCardScope;
import br.com.wdc.petshop.presentation.presenter.restricted.dashboard.ProductsCardScope;
import br.com.wdc.petshop.presentation.presenter.restricted.dashboard.SalesCardScope;
import br.com.wdc.petshop.presentation.presenter.restricted.dashboard.ScheduleCardScope;
import br.com.wdc.petshop.presentation.presenter.restricted.stock.StockKeys;
import org.junit.After;
import org.junit.AfterClass;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

/** The dashboard's cards, their stack in the address, and the period, on a test host over a server of their own. */
public class DashboardTest {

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
    public void theCards_stackedInTheAddress_withOneRequestsFigures() {
        this.app.flip("dashboard");
        assertSame(DashboardKeys.PLACE, this.app.lastPlace());
        var s = dashboard();
        assertEquals(6, s.cards.get()
                .size());
        assertTrue(s.isDefault.get());
        assertEquals(List.of(), s.hidden.get());
        var schedule = (ScheduleCardScope) s.cards.get()
                .get(0);
        assertFalse(schedule.loading.get());
        assertTrue(schedule.first.get());
        assertTrue(schedule.next.get()
                .size() <= 8);
        var sales = (SalesCardScope) s.cards.get()
                .get(1);
        assertEquals(30, sales.daily.get()
                .size());
        var goal = (GoalCardScope) s.cards.get()
                .get(2);
        assertTrue(goal.monthly.get() > 0);
        var products = (ProductsCardScope) s.cards.get()
                .get(4);
        assertTrue(products.products.get()
                .stream()
                .allMatch(product -> product.weight >= 1 && product.weight <= 5));

        // arranged by the reader: in the address
        sales.onMoveUp.run();
        assertEquals("dashboard?pn-cards=sales%2Cschedule%2Cgoals%2Ccampaigns%2Cproducts%2Calerts", address());
        assertSame(sales, s.cards.get()
                .get(0));
        assertTrue(sales.first.get());
        assertFalse(schedule.first.get());
        goal.onRemove.run();
        assertEquals(List.of(DashboardCardKind.GOALS), s.hidden.get());
        assertFalse(s.isDefault.get());
        s.onAddCard.run(DashboardCardKind.GOALS);
        var added = (GoalCardScope) s.cards.get()
                .get(5);
        assertFalse("a card added shows the figures at hand", added.loading.get());
        assertEquals(goal.monthly.get(), added.monthly.get());
        s.onResetCards.run();
        assertEquals("dashboard", address());

        // the period
        ((PeriodPickerScope) s.periodPicker.get()).onPick.run(Period.DAYS7);
        assertEquals("dashboard?pn-period=7d", address());
        assertEquals(7, ((SalesCardScope) s.cards.get()
                .get(1)).daily.get()
                        .size());

        // a link opens the same dashboard; a card opens its section
        this.app.flip("dashboard?pn-cards=alerts");
        s = dashboard();
        assertEquals(1, s.cards.get()
                .size());
        ((AlertsCardScope) s.cards.get()
                .get(0)).onOpenStock.run();
        assertSame(StockKeys.PLACE, this.app.lastPlace());
        assertTrue(address().contains("alerts"));
    }

    private DashboardScope dashboard() {
        return (DashboardScope) ((RestrictedScope) this.app.content()).content.get();
    }

    private String address() {
        return this.app.host.history()
                .current();
    }
}
