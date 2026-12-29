package br.com.wdc.petshop.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.util.List;

import br.com.wdc.framework.api.Api;
import br.com.wdc.framework.api.ApiException;
import br.com.wdc.petshop.api.profile.ProfileQuery;
import br.com.wdc.petshop.api.profile.ProfileQuery.UnitSummary;
import br.com.wdc.petshop.api.user.UserStructs.Profile;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

/** The staff sign in over REST with SCRAM, and the pet shop says who they are. */
public class SignInTest {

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
    public void aManagerSignsIn_andSeesEveryUnit() {
        var session = server.clientSession();
        var signedIn = session.signIn("ana", "petshop");
        assertEquals("Ana Ribeiro", signedIn.user()
                .name());
        assertEquals(List.of("MANAGER"), signedIn.user()
                .roles());

        var profile = session.actions()
                .run(new ProfileQuery())
                .profile();
        assertEquals("ana", profile.login());
        assertEquals(Profile.MANAGER, profile.profile());
        assertEquals("AR", profile.initials());
        assertEquals(200, profile.hue()
                .intValue());
        assertEquals(List.of("São Paulo", "Campinas", "Curitiba", "Belo Horizonte"), profile.units()
                .stream()
                .map(UnitSummary::name)
                .toList());
        session.signOut();
    }

    @Test
    public void aVeterinarianSeesTheUnitsTheyWorkIn() {
        var session = server.clientSession();
        session.signIn("CARLA", "petshop");
        var profile = session.actions()
                .run(new ProfileQuery())
                .profile();
        assertEquals("the login is found whatever its case", "carla", profile.login());
        assertEquals(List.of(1L, 2L), profile.units()
                .stream()
                .map(UnitSummary::id)
                .toList());
        session.signOut();
    }

    @Test
    public void aWrongPasswordSignsNobodyIn() {
        var session = server.clientSession();
        var refused = assertThrows(ApiException.class, () -> session.signIn("bruno", "not-the-password"));
        assertTrue(refused.code(), refused.code()
                .startsWith("session."));
    }

    @Test
    public void withoutASession_theProfileIsRefused() {
        var session = server.clientSession();
        var actions = session.actions();
        var profile = new ProfileQuery();
        var refused = assertThrows(ApiException.class, () -> actions.run(profile));
        assertTrue(refused.is(Api.Error.SESSION_EXPIRED));
    }
}
