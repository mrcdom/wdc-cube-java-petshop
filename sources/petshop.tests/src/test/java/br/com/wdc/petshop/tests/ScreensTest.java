package br.com.wdc.petshop.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.List;

import br.com.wdc.petshop.api.impl.PetshopApiImpls;
import br.com.wdc.petshop.presentation.presenter.account.signin.SignInScope;
import org.junit.After;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

/**
 * What each screen asks of the server as it opens, over the seeded database: the actions, in their order, and the SQL
 * statements they run in all. A screen asks each thing once, and what it already holds (the staff, the kinds of
 * service) it does not ask again; a list comes a page at a time.
 */
public class ScreensTest {

    private static TestServer server;

    private final ActionLog log = new ActionLog();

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

    @Test
    public void eachSection_asksWhatItShows_once() {
        signIn();
        opens("schedule", 6, "UserQuery", "ServiceCategoryQuery", "VisitQuery", "OpeningHoursQuery");
        opens("customers", 3, "CustomerFacetsGet", "CustomerQuery");
        opens("pets", 3, "PetFacetsGet", "PetQuery");
        opens("pos", 1, "ServiceQuery");
        opens("sales", 4, "SaleQuery", "UserQuery");
        opens("cash", 2, "CashRegisterQuery");
        opens("services", 1, "ServiceQuery", "ServiceCategoryQuery");
        opens("products", 10, "CategoryQuery", "TagQuery", "SupplierQuery", "ProductFacetsGet", "ProductQuery");
        opens("stock", 3, "StockQuery");
        opens("suppliers", 1, "SupplierQuery");
        opens("campaigns", 2, "CampaignQuery");
        opens("reports", 7, "SalesReportGet");
        opens("breeds", 2, "SpeciesQuery", "BreedQuery");
        opens("settings", 2, "UnitGet");
        opens("dashboard", 11, "DashboardGet");
    }

    @Test
    public void theRecords_tabByTab_askWhatTheTabShows() {
        signIn();
        opens("customers-detail?cf-customer=1", 1, "CustomerGet", "CepGet");
        opens("customers-detail?cf-customer=1&cf-tab=pets", 1, "PetQuery");
        opens("customers-detail?cf-customer=1&cf-tab=history", 3, "CustomerHistoryGet");
        opens("pets-detail?pf-pet=5&pf-tab=data", 2, "PetGet", "BreedQuery");
        // the record at hand: its weights and photos came with it
        opens("pets-detail?pf-pet=5&pf-tab=weight", 0);
        opens("pets-detail?pf-pet=5&pf-tab=vaccines", 2, "VaccineQuery");
        opens("pets-detail?pf-pet=5&pf-tab=photos", 0);
        opens("pets-detail?pf-pet=264&pf-tab=pedigree", 4, "PetGet", "PedigreeGet");
        opens("schedule-new", 8, "UserQuery", "ServiceCategoryQuery", "VisitQuery", "OpeningHoursQuery", "ServiceQuery",
                "ServiceCategoryQuery");
        opens("settings?cg-section=users", 1, "UserQuery");
        opens("settings?cg-section=appearance", 0);
        opens("reports?re-tab=stores", 7, "SalesReportGet");
        opens("reports?re-tab=services", 6, "TreeReportGet", "VisitWeeksGet");
        opens("reports?re-tab=catalog", 4, "TreeReportGet");
        opens("reports?re-tab=referrals", 3, "ReferralsGet");
    }

    // :: Helpers

    /** Signed in as the manager of every unit, at the dashboard. */
    private void signIn() {
        this.app = new PetshopTestApplication(this.log.recording(PetshopApiImpls::actionsThroughCodecs));
        this.app.host.startAt("");
        var signIn = (SignInScope) this.app.content();
        signIn.onSignIn.run("ana", "petshop");
        assertEquals(0, signIn.error.code());
        // the challenge and the sign-in, kept signed in (framework FR-44): 2 and 7
        var signedIn = this.log.drain()
                .stream()
                .filter(run -> run.action()
                        .startsWith("SignIn"))
                .mapToInt(ActionLog.Run::statements)
                .sum();
        assertTrue("sign-in: " + signedIn + " statements, at most 9", signedIn <= 9);
    }

    /** {@code address} opened asks for {@code actions}, in their order, in {@code most} statements at most. */
    private void opens(String address, int most, String... actions) {
        this.app.flip(address);
        var runs = this.log.drain();
        assertEquals(address, List.of(actions), runs.stream()
                .map(ActionLog.Run::action)
                .toList());
        var statements = runs.stream()
                .mapToInt(ActionLog.Run::statements)
                .sum();
        assertTrue(address + ": " + statements + " statements, at most " + most + " " + runs, statements <= most);
    }
}
