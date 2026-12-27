package br.com.wdc.petshop.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.nio.file.Path;
import java.util.List;

import org.junit.After;
import org.junit.AfterClass;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

import br.com.wdc.framework.codegen.PlaceKeysCheck;
import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.StorageKeys;
import br.com.wdc.petshop.presentation.presenter.RootKeys;
import br.com.wdc.petshop.presentation.presenter.account.forgot.ForgotPasswordKeys;
import br.com.wdc.petshop.presentation.presenter.account.forgot.ForgotPasswordScope;
import br.com.wdc.petshop.presentation.presenter.account.signin.SignInKeys;
import br.com.wdc.petshop.presentation.presenter.account.signin.SignInScope;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedScope;
import br.com.wdc.petshop.presentation.presenter.restricted.SectionScope;
import br.com.wdc.petshop.presentation.presenter.restricted.dashboard.DashboardKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.pets.list.PetListKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.pos.PosKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.schedule.ScheduleKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.tour.TourScope;

/** The door and the store's shell, on a test host over a server of their own. */
public class ShellTest {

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

    // :: The door

    @Test
    public void withoutASession_theStoreSendsToTheSignIn() {
        this.app.host.startAt("");
        assertSame(SignInKeys.PLACE, this.app.lastPlace());
        assertEquals("the store itself is where the user was going", "sign-in?en-next=store", this.app.host.history()
                .current());
        assertTrue(this.app.content() instanceof SignInScope);
    }

    @Test
    public void theSignInBringsBackWhereTheUserWasGoing() {
        this.app.host.startAt("pets?lj-unit=2");
        assertSame(SignInKeys.PLACE, this.app.lastPlace());
        assertEquals("pets?lj-unit=2", new SignInKeys(this.app, CubeIntent.parse(this.app.host.history()
                .current())).next());
        assertEquals("the refused address left no entry", 1, this.app.host.history()
                .entries()
                .size());

        signIn("carla");
        assertSame("the section goes on to its list", PetListKeys.PLACE, this.app.lastPlace());
        assertEquals("pets-list?lj-unit=2", this.app.host.history()
                .current());
        assertEquals(Long.valueOf(2), shell().unitId.get());
    }

    @Test
    public void aReusedSignIn_forgetsAnEarlierDestination() {
        new SignInKeys(this.app).withNext("pets")
                .flip();
        // the same presenter, reached by an address without next
        this.app.flip("sign-in");
        signIn("ana");
        assertSame(DashboardKeys.PLACE, this.app.lastPlace());
    }

    @Test
    public void theSignInGoesToTheNextAddress() {
        new SignInKeys(this.app).withNext("pets?lj-unit=2")
                .flip();
        assertSame(SignInKeys.PLACE, this.app.lastPlace());
        assertEquals("pets?lj-unit=2", new SignInKeys(this.app, CubeIntent.parse(this.app.host.history()
                .current())).next());

        signIn("carla");
        assertSame("the section goes on to its list", PetListKeys.PLACE, this.app.lastPlace());
        assertEquals("pets-list?lj-unit=2", this.app.host.history()
                .current());
        assertEquals(Long.valueOf(2), shell().unitId.get());
    }

    @Test
    public void aWrongPassword_staysAtTheSignIn() {
        new SignInKeys(this.app).flip();
        var signIn = (SignInScope) this.app.content();
        signIn.onSignIn.run("bruno", "not-the-password");
        assertSame(SignInKeys.PLACE, this.app.lastPlace());
        assertEquals(1, signIn.error.code());
        assertEquals(Messages.errorSigninUnrecognized(), signIn.error.message());
        assertEquals("bruno", signIn.login.get());
        assertFalse(signIn.busy.get());
    }

    @Test
    public void theRecoveryOfAPassword_saysTheInstructionsWereSent() {
        new SignInKeys(this.app).flip();
        ((SignInScope) this.app.content()).onForgot.run("davi");
        assertSame(ForgotPasswordKeys.PLACE, this.app.lastPlace());
        var forgot = (ForgotPasswordScope) this.app.content();
        assertEquals("davi", forgot.login.get());

        forgot.onSend.run("davi");
        assertEquals(Messages.accountSent("davi"), forgot.sent.get());
        assertEquals("forgot-password?rs-login=davi", this.app.host.history()
                .current());

        forgot.onBack.run();
        assertSame(SignInKeys.PLACE, this.app.lastPlace());
    }

    // :: The shell

    @Test
    public void aManager_landsOnTheDashboard_withEverySection() {
        new SignInKeys(this.app).flip();
        signIn("ana");
        assertSame(DashboardKeys.PLACE, this.app.lastPlace());
        var shell = shell();
        assertEquals("Ana Ribeiro", shell.userName.get());
        assertEquals("AR", shell.userInitials.get());
        assertEquals(Messages.profilesManager(), shell.profileLabel.get());
        assertEquals(15, shell.menu.get()
                .size());
        assertEquals(4, shell.units.get()
                .size());
        assertEquals("the default unit stays out of the address", "dashboard", this.app.host.history()
                .current());
        assertTrue(shell.menu.get()
                .getFirst().current.get());
        assertEquals("dashboard", section().section.get());
    }

    @Test
    public void theFrontDesk_seesItsSections_andIsKeptOutOfTheOthers() {
        new SignInKeys(this.app).flip();
        signIn("bruno");
        assertSame(ScheduleKeys.PLACE, this.app.lastPlace());
        assertEquals(List.of("schedule", "customers", "pets", "pos", "sales"), shell().menu.get()
                .stream()
                .map(item -> item.icon.get())
                .toList());

        new DashboardKeys(this.app).flip();
        assertSame("refused, the first section of the profile instead", ScheduleKeys.PLACE, this.app.lastPlace());
    }

    @Test
    public void theMenuGoesToASection() {
        new SignInKeys(this.app).flip();
        signIn("ana");
        var pets = shell().menu.get()
                .stream()
                .filter(item -> "pets".equals(item.icon.get()))
                .findFirst()
                .orElseThrow();
        var before = shell().menu.get();
        pets.onSelect.run();
        assertSame(PetListKeys.PLACE, this.app.lastPlace());
        assertTrue(pets.current.get());
        assertSame("the items stay the same scopes", before, shell().menu.get());
    }

    @Test
    public void switchingTheUnit_travelsToTheSameScreen_withTheUnit() {
        new SignInKeys(this.app).flip();
        signIn("ana");
        shell().onSelectUnit.run(3L);
        assertSame(DashboardKeys.PLACE, this.app.lastPlace());
        assertEquals("dashboard?lj-unit=3", this.app.host.history()
                .current());
        assertEquals(Long.valueOf(3), section().unitId.get());

        shell().onSelectUnit.run(99L);
        assertEquals("not one of the user's units: nothing changes", Long.valueOf(3), shell().unitId.get());

        shell().onSelectUnit.run(1L);
        assertEquals("dashboard", this.app.host.history()
                .current());
    }

    @Test
    public void anAddressWithAnotherUsersUnit_opensTheDefault() {
        new SignInKeys(this.app).flip();
        signIn("carla");
        this.app.flip("pets?lj-unit=4");
        assertEquals(Long.valueOf(1), shell().unitId.get());
        assertEquals("pets-list", this.app.host.history()
                .current());
    }

    @Test
    public void theTour_opensOverTheScreen_turnsItsPages_andCloses() {
        new SignInKeys(this.app).flip();
        signIn("ana");
        var screen = shell().content.get();

        shell().onOpenTour.run();
        var tour = (TourScope) this.app.getRootScope().modal.get();
        assertNotNull(tour);
        assertEquals(Integer.valueOf(1), tour.page.get());
        assertEquals("dashboard?lj-tour=1", this.app.host.history()
                .current());

        tour.onPage.run(3);
        assertEquals("dashboard?lj-tour=3", this.app.host.history()
                .current());
        assertSame("the screen behind stays", screen, shell().content.get());

        tour.onClose.run();
        assertNull(this.app.getRootScope().modal.get());
        assertEquals("dashboard", this.app.host.history()
                .current());
    }

    @Test
    public void theTour_opensFromTheAddress() {
        new SignInKeys(this.app).flip();
        signIn("ana");
        this.app.flip("pets?lj-tour=2");
        var tour = (TourScope) this.app.getRootScope().modal.get();
        assertEquals(Integer.valueOf(2), tour.page.get());

        this.app.flip("pets?lj-tour=9");
        assertNull("no such page: closed", this.app.getRootScope().modal.get());
    }

    @Test
    public void theMenuCollapsed_isRememberedByTheClient() {
        new SignInKeys(this.app).flip();
        signIn("ana");
        shell().onToggleMenu.run();
        assertFalse(shell().menuExpanded.get());
        assertEquals("collapsed", this.app.clientPersistentStore()
                .get("petshop.menu"));
    }

    @Test
    public void signingOut_goesBackToTheDoor() {
        new SignInKeys(this.app).flip();
        signIn("elisa");
        shell().onSignOut.run();
        assertSame(SignInKeys.PLACE, this.app.lastPlace());
        assertNull(this.app.getProfile());
        assertNull(this.app.user());

        new RestrictedKeys(this.app).flip();
        assertSame(SignInKeys.PLACE, this.app.lastPlace());
    }

    // :: The session kept by the client

    @Test
    public void theSessionKeptByTheClient_opensTheStoreAgain_andSigningOutForgetsIt() {
        new SignInKeys(this.app).flip();
        signIn("elisa");
        var token = keptToken(this.app);
        assertNotNull("the sign-in is kept by the client", token);

        // another start of the page, its client keeping the token: the store again, without the sign-in
        var again = startedWith(token);
        try {
            assertSame("the cashier's first section", PosKeys.PLACE, again.lastPlace());
            assertEquals("Elisa Prado", ((RestrictedScope) again.content()).userName.get());

            ((RestrictedScope) again.content()).onSignOut.run();
            assertSame(SignInKeys.PLACE, again.lastPlace());
            assertNull("signing out forgets it", keptToken(again));
        } finally {
            again.release();
        }

        var afterSignOut = startedWith(token);
        try {
            assertSame("a token signed out opens nothing", SignInKeys.PLACE, afterSignOut.lastPlace());
        } finally {
            afterSignOut.release();
        }
    }

    /** The token the client of {@code app} keeps across starts. */
    private static String keptToken(PetshopTestApplication app) {
        return app.clientPersistentStore()
                .secure()
                .get(StorageKeys.AUTH_TOKEN);
    }

    /** A new start of the page, its client keeping {@code token}. */
    private static PetshopTestApplication startedWith(String token) {
        var app = new PetshopTestApplication();
        app.clientPersistentStore()
                .secure()
                .set(StorageKeys.AUTH_TOKEN, token);
        app.host.startAt("");
        return app;
    }

    // :: Keys

    @Test
    public void theKeysClassesAreSound() {
        PlaceKeysCheck.assertSound(Path.of("../petshop.presentation/src/main/java"), PetshopApplication.PLACES);
    }

    @Test
    public void anUnknownAddressResolvesToTheRoot() {
        assertSame(RootKeys.PLACE, this.app.placeOf("nowhere"));
    }

    @Test
    public void theNextAddressIsOneOfTheApplications() {
        assertNull(nextOf("https://elsewhere.example"));
        assertNull(nextOf("sign-in"));
        assertEquals("pets?lj-unit=2", nextOf("pets?lj-unit=2"));
    }

    // :: Helpers

    private String nextOf(String next) {
        var intent = new CubeIntent();
        return new SignInKeys(this.app, intent).withNext(next)
                .next();
    }

    private void signIn(String login) {
        var signIn = (SignInScope) this.app.content();
        signIn.onSignIn.run(login, "petshop");
        assertEquals("signed in: " + signIn.error.message(), 0, signIn.error.code());
    }

    private RestrictedScope shell() {
        return (RestrictedScope) this.app.content();
    }

    private SectionScope section() {
        return (SectionScope) shell().content.get();
    }
}
