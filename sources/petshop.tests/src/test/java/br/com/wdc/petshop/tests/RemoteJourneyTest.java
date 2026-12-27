package br.com.wdc.petshop.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

import br.com.wdc.framework.cube.remote.bridge.java.MapClientStorage;
import br.com.wdc.petshop.i18n.PetshopMessages;

/**
 * The pet shop end to end, as a page drives it: the server's real host over its own database, reached over the
 * WebSocket by the framework's Java client, with no browser. The presenters' rules have their own tests (on the test
 * host); here, what joins them to a page: the session's start, the sign-in, the address, the session kept by the
 * client, and a server that goes away and comes back.
 */
public class RemoteJourneyTest {

    private static TestServer server;

    @BeforeClass
    public static void start() throws Exception {
        server = new TestServer();
    }

    @AfterClass
    public static void stop() throws Exception {
        server.close();
    }

    @Test
    public void aManagerSignsIn_andLandsOnTheDashboard_withEverySection() throws Exception {
        try (var page = RemotePage.open(server.base().toString(), null, null)) {
            assertNotNull("the start is the sign-in", page.signIn());
            assertEquals("sign-in", page.place());

            page.signIn("ana", "petshop");
            page.until("the shell", () -> page.shell() != null && page.section() != null);
            assertEquals("dashboard", page.place());
            assertEquals("Ana Ribeiro", page.shell()
                    .getString("userName"));
            assertEquals(PetshopMessages.PROFILES_MANAGER, page.shell()
                    .getMap("profileLabel")
                    .get("key"));
            assertEquals(15, page.sections()
                    .size());
            assertEquals("dashboard", page.section()
                    .getString("section"));
        }
    }

    @Test
    public void aWrongPassword_isRefused_andKeepsTheSignIn() throws Exception {
        try (var page = RemotePage.open(server.base().toString(), null, null)) {
            page.signIn("ana", "wrong");
            page.until("the refusal", () -> page.signIn() != null && page.signIn()
                    .hasField("error"));
            assertEquals(PetshopMessages.ERROR_SIGNIN_UNRECOGNIZED, ((java.util.Map<?, ?>) page.signIn()
                    .getMap("error")
                    .get("message")).get("key"));
            assertNull(page.shell());
        }
    }

    @Test
    public void theFrontDesk_seesOnlyItsSections() throws Exception {
        try (var page = RemotePage.open(server.base().toString(), null, null)) {
            page.signIn("bruno", "petshop");
            page.until("the shell", () -> page.section() != null);
            assertEquals("schedule", page.place());
            assertEquals(List.of("schedule", "customers", "pets", "pos", "sales"), page.sections());
        }
    }

    @Test
    public void anAddressKept_comesBackAfterTheSignIn() throws Exception {
        String bookmark;
        try (var page = RemotePage.open(server.base().toString(), null, null)) {
            page.signIn("carla", "petshop");
            page.until("the shell", () -> page.section() != null);
            page.select("pets");
            page.until("the pets", () -> "pets".equals(page.place()));
            bookmark = page.address();
            page.signOut();
            page.until("the sign-in", () -> page.signIn() != null);
        }
        // another page, with nothing kept: the address the user had leads to the sign-in, then back to it
        try (var page = RemotePage.open(server.base().toString(), bookmark, null)) {
            assertEquals("sign-in", page.place());
            assertTrue(page.address(), page.address()
                    .contains("en-next=pets"));
            page.signIn("carla", "petshop");
            page.until("the pets", () -> "pets".equals(page.place()) && page.section() != null);
            assertEquals("pets", page.section()
                    .getString("section"));
        }
    }

    @Test
    public void theSessionKeptByTheClient_opensTheStoreAgain_andSigningOutForgetsIt() throws Exception {
        var kept = new MapClientStorage();
        try (var page = RemotePage.open(server.base().toString(), null, kept)) {
            page.signIn("elisa", "petshop");
            page.until("the shell", () -> page.section() != null);
        }
        try (var page = RemotePage.open(server.base().toString(), null, kept)) {
            page.until("the shell, from what the client kept", () -> page.section() != null);
            assertEquals("Elisa Prado", page.shell()
                    .getString("userName"));
            page.signOut();
            page.until("the sign-in", () -> page.signIn() != null);
        }
        try (var page = RemotePage.open(server.base().toString(), null, kept)) {
            assertNotNull("signed out: nothing kept opens the store", page.signIn());
        }
    }

    @Test
    public void aServerThatGoesAwayAndComesBack_findsThePageWhereItWas() throws Exception {
        var kept = new MapClientStorage();
        try (var page = RemotePage.open(server.base().toString(), null, kept)) {
            page.signIn("ana", "petshop");
            page.until("the shell", () -> page.section() != null);
            page.select("stock");
            page.until("the stock", () -> "stock".equals(page.place()));

            server.restart();
            // the page connects again on its own, and is where it was, signed in
            page.until("the page back, connected", () -> page.browser() != null && !page.browser()
                    .hasField("error") && page.section() != null && "stock".equals(page.section()
                            .getString("section")));
            page.select("reports");
            page.until("the reports", () -> "reports".equals(page.place()));
            assertEquals("Ana Ribeiro", page.shell()
                    .getString("userName"));
        }
    }
}
