package br.com.wdc.petshop.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.util.List;

import br.com.wdc.framework.api.ActionRunner;
import br.com.wdc.framework.api.ApiError;
import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.commons.locale.ClientLocale;
import br.com.wdc.petshop.api.report.BasketGet;
import br.com.wdc.petshop.api.report.DashboardGet;
import br.com.wdc.petshop.api.report.ReferralsGet;
import br.com.wdc.petshop.api.report.ReferralsGet.ReferralNode;
import br.com.wdc.petshop.api.report.ReportStructs;
import br.com.wdc.petshop.api.report.ReportStructs.ReportNode;
import br.com.wdc.petshop.api.report.ReportStructs.ReportNodeKind;
import br.com.wdc.petshop.api.report.ReportStructs.ReportPeriod;
import br.com.wdc.petshop.api.report.ReportStructs.ReportTree;
import br.com.wdc.petshop.api.report.SalesReportGet;
import br.com.wdc.petshop.api.report.SalesReportGet.SellerTotal;
import br.com.wdc.petshop.api.report.StateReportGet;
import br.com.wdc.petshop.api.report.TreeReportGet;
import br.com.wdc.petshop.api.report.VisitWeeksGet;
import br.com.wdc.petshop.api.visit.VisitStructs.VisitStatus;
import br.com.wdc.petshop.presentation.presenter.account.signin.SignInScope;
import org.junit.After;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

/** The reports' actions (subject {@code report}), over the seeded sales, stock, visits and customers. */
public class ReportActionsTest {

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

    private static void assertFails(ApiError error, Runnable call) {
        var failure = assertThrows(ApiException.class, call::run);
        assertEquals(error.code(), failure.code());
    }

    @Test
    public void theDashboardsBanners_inTheRequestsLanguage() {
        var actions = as("ana");
        var inEnglish = actions.run(new DashboardGet())
                .dashboard()
                .campaigns();
        assertFalse(inEnglish.isEmpty());
        this.app.setClientLocale(new ClientLocale("pt-BR", "UTC"));
        var inPortuguese = actions.run(new DashboardGet())
                .dashboard()
                .campaigns();
        assertEquals(inEnglish.size(), inPortuguese.size());
        for (var i = 0; i < inEnglish.size(); i++) {
            assertEquals(inEnglish.get(i)
                    .id(),
                    inPortuguese.get(i)
                            .id());
            assertNotEquals("the title translated", inEnglish.get(i)
                    .title(),
                    inPortuguese.get(i)
                            .title());
        }
    }

    @Test
    public void theSales_byUnitAndDay_byMethod_bySeller() {
        var manager = as("ana");
        var report = manager.run(new SalesReportGet().withPeriod(ReportPeriod.DAYS30))
                .report();
        assertEquals("every unit of hers", 4, report.units()
                .size());
        assertEquals(30, report.days()
                .size());
        var byDays = report.days()
                .stream()
                .flatMap(day -> day.values()
                        .stream())
                .mapToLong(Long::longValue)
                .sum();
        assertTrue(byDays > 0);
        assertEquals("the sellers sum the same sales", byDays, report.sellers()
                .stream()
                .mapToLong(SellerTotal::amount)
                .sum());
        for (var i = 1; i < report.sellers()
                .size(); i++) {
            assertTrue(report.sellers()
                    .get(i - 1)
                    .amount() >= report.sellers()
                            .get(i)
                            .amount());
        }
        assertTrue(report.methods()
                .stream()
                .anyMatch(method -> method.amount() > 0));

        var unit = manager.run(new SalesReportGet().withUnitId(1L))
                .report();
        assertEquals("the units compared are the chain's", 4, unit.units()
                .size());
        assertTrue(unit.sellers()
                .stream()
                .mapToLong(SellerTotal::amount)
                .sum() < byDays);
        assertFails(ReportStructs.Error.UNIT_NOT_YOURS, () -> as("bruno").run(new SalesReportGet().withUnitId(2L)));
    }

    @Test
    public void theStates_theTrees_andTheWeeks() {
        var manager = as("ana");
        var states = manager.run(new StateReportGet())
                .states();
        assertFalse(states.isEmpty());
        assertTrue(states.stream()
                .allMatch(state -> state.state()
                        .length() == 2 && state.customers() > 0));
        for (var name : ReportTree.values()) {
            var tree = manager.run(new TreeReportGet().withName(name))
                    .tree();
            assertEquals(name.name(), ReportNodeKind.ROOT, tree.kind());
            assertTrue(name.name(), tree.value() > 0);
            assertSorted(tree);
        }
        var top = manager.run(new TreeReportGet().withName(ReportTree.TOP_PRODUCTS))
                .tree();
        assertTrue(top.children()
                .size() <= 8);
        assertTrue(top.children()
                .stream()
                .allMatch(category -> category.customers() != null && category.children()
                        .size() <= 5));
        var services = manager.run(new TreeReportGet().withName(ReportTree.SERVICE_REVENUE))
                .tree();
        var size = services.children()
                .get(0)
                .children()
                .get(0)
                .children()
                .get(0);
        assertEquals(ReportNodeKind.SIZE, size.kind());
        assertTrue(List.of("S", "M", "L", "XL")
                .contains(size.name()));
        assertNull(services.customers());
        assertFails(br.com.wdc.framework.api.Api.Error.INVALID_INPUT,
                () -> manager.run(new TreeReportGet().withName(null)));

        var weeks = manager.run(new VisitWeeksGet().withUnitId(1L))
                .weeks();
        assertFalse(weeks.isEmpty());
        assertTrue(weeks.stream()
                .allMatch(week -> week.counts()
                        .size() == 7));
        assertTrue(weeks.get(0)
                .week()
                .compareTo(weeks.get(weeks.size() - 1)
                        .week()) < 0);
    }

    @Test
    public void theReferrals_andTheBasket() {
        var manager = as("ana");
        var graph = manager.run(new ReferralsGet())
                .graph();
        assertFalse(graph.links()
                .isEmpty());
        var ids = graph.nodes()
                .stream()
                .map(ReferralNode::id)
                .toList();
        assertTrue(graph.links()
                .stream()
                .allMatch(link -> ids.contains(link.source()) && ids.contains(link.target())));
        assertEquals(graph.links()
                .size(),
                graph.nodes()
                        .stream()
                        .mapToLong(ReferralNode::referrals)
                        .sum());
        // the networks shown, within the bound; the list and the counts of the whole network
        assertTrue(graph.nodes()
                .size() <= ReferralsGet.MOST);
        assertTrue(graph.linkCount() >= graph.links()
                .size());
        assertTrue(graph.peopleCount() >= graph.nodes()
                .size());
        assertEquals(ReferralsGet.TOP, graph.top()
                .size());
        assertTrue(graph.top()
                .get(0)
                .referrals() >= graph.top()
                        .get(ReferralsGet.TOP - 1)
                        .referrals());
        assertFalse(graph.top()
                .get(0)
                .name()
                .isEmpty());

        var basket = manager.run(new BasketGet())
                .graph();
        assertTrue(basket.nodes()
                .get(0)
                .center());
        assertTrue(basket.links()
                .size() <= 12);
        var center = basket.nodes()
                .get(0)
                .id();
        var other = basket.nodes()
                .get(1)
                .id();
        var again = manager.run(new BasketGet().withProductId(other))
                .graph();
        assertEquals(other, again.nodes()
                .get(0)
                .id());
        assertTrue("they sell together both ways", again.nodes()
                .stream()
                .anyMatch(node -> node.id()
                        .equals(center)));
        assertFails(ReportStructs.Error.PRODUCT_NOT_FOUND, () -> manager.run(new BasketGet().withProductId(
                999_999_999L)));
    }

    @Test
    public void theDashboard_inOneRequest() {
        var manager = as("ana");
        var all = manager.run(new DashboardGet())
                .dashboard();
        assertEquals(java.time.LocalDate.now()
                .toString(), all.date());
        assertEquals(30, all.daily()
                .size());
        assertEquals(all.visits()
                .total()
                .longValue(),
                all.visits()
                        .done()
                        + all.visits()
                                .inProgress()
                        + all.visits()
                                .upcoming()
                        + all.visits()
                                .cancelled());
        assertTrue(all.occupancy() >= 0 && all.occupancy() <= 1);
        assertTrue(all.goal()
                .monthly() > 0);
        assertTrue(all.topProducts()
                .size() <= 20);
        for (var i = 1; i < all.topProducts()
                .size(); i++) {
            assertTrue(all.topProducts()
                    .get(i - 1)
                    .quantity() >= all.topProducts()
                            .get(i)
                            .quantity());
        }
        assertTrue(all.next()
                .size() <= 8);
        assertTrue(all.next()
                .stream()
                .allMatch(visit -> List.of(VisitStatus.SCHEDULED, VisitStatus.CONFIRMED)
                        .contains(visit.status())));
        var one = manager.run(new DashboardGet()
                .withUnitId(1L)
                .withPeriod(ReportPeriod.DAYS7))
                .dashboard();
        assertEquals(7, one.daily()
                .size());
        assertTrue(one.goal()
                .monthly() < all.goal()
                        .monthly());
        assertFails(ReportStructs.Error.UNIT_NOT_YOURS, () -> as("bruno").run(new DashboardGet().withUnitId(2L)));
    }

    /** Each node's children by value, the largest first, none without value. */
    private static void assertSorted(ReportNode node) {
        for (var i = 0; i < node.children()
                .size(); i++) {
            var child = node.children()
                    .get(i);
            assertTrue(child.value() > 0);
            if (i > 0) {
                assertTrue(node.children()
                        .get(i - 1)
                        .value() >= child.value());
            }
            assertSorted(child);
        }
    }
}
