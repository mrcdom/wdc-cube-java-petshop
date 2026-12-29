package br.com.wdc.petshop.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;

import java.util.ArrayList;
import java.util.List;

import br.com.wdc.framework.api.ActionRunner;
import br.com.wdc.framework.api.Api;
import br.com.wdc.framework.api.ApiError;
import br.com.wdc.framework.api.ApiException;
import br.com.wdc.petshop.api.unit.UnitGet;
import br.com.wdc.petshop.api.unit.UnitStructs;
import br.com.wdc.petshop.api.unit.UnitStructs.DayHours;
import br.com.wdc.petshop.api.unit.UnitStructs.UnitFields;
import br.com.wdc.petshop.api.unit.UnitUpdate;
import br.com.wdc.petshop.api.user.UserCreate;
import br.com.wdc.petshop.api.user.UserDelete;
import br.com.wdc.petshop.api.user.UserGet;
import br.com.wdc.petshop.api.user.UserQuery;
import br.com.wdc.petshop.api.user.UserQuery.UserRow;
import br.com.wdc.petshop.api.user.UserStructs;
import br.com.wdc.petshop.api.user.UserStructs.Profile;
import br.com.wdc.petshop.api.user.UserStructs.UserFields;
import br.com.wdc.petshop.api.user.UserUpdate;
import br.com.wdc.petshop.presentation.presenter.account.signin.SignInScope;
import org.junit.After;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

/** The settings' actions (subjects {@code unit} and {@code user}): a unit's save, the users' and their rules. */
public class SettingsActionsTest {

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

    private ActionRunner as(String login, String password) {
        if (this.app != null) {
            this.app.release();
        }
        this.app = new PetshopTestApplication();
        this.app.host.startAt("");
        var signIn = (SignInScope) this.app.content();
        signIn.onSignIn.run(login, password);
        assertEquals(0, signIn.error.code());
        return this.app.actions();
    }

    private static void assertFails(ApiError error, Runnable call) {
        var failure = assertThrows(ApiException.class, call::run);
        assertEquals(error.code(), failure.code());
    }

    private static UserRow user(ActionRunner actions, String login) {
        return actions.run(new UserQuery())
                .users()
                .stream()
                .filter(user -> login.equals(user.login()))
                .findFirst()
                .orElseThrow();
    }

    @Test
    public void aUnit_readAndSaved_itsFieldsChecked() {
        var manager = as("ana", "petshop");
        var unitId = user(manager, "ana").unitIds()
                .get(0);
        var unit = manager.run(new UnitGet().withUnitId(unitId))
                .unit();
        assertEquals(7, unit.hours()
                .size());
        assertEquals(0, (int) unit.hours()
                .get(0)
                .weekday());

        var hours = new ArrayList<>(unit.hours());
        hours.set(0, new DayHours(0, null, null));
        hours.set(6, new DayHours(6, "09:00", "13:00"));
        var saved = manager.run(new UnitUpdate()
                .withUnitId(unitId)
                .withFields(new UnitFields("Loja Centro", 9_000_000L, hours, List.of("2027-01-01", "2026-12-25",
                        "2027-01-01"))))
                .unit();
        assertEquals("Loja Centro", saved.name());
        assertEquals(9_000_000L, (long) saved.monthlyGoal());
        assertNull("closed", saved.hours()
                .get(0)
                .opensAt());
        assertEquals("13:00", saved.hours()
                .get(6)
                .closesAt());
        assertEquals("in order, once each", List.of("2026-12-25", "2027-01-01"), saved.holidays());

        var badDay = new ArrayList<>(hours);
        badDay.set(1, new DayHours(1, "18:00", "08:00"));
        assertFails(UnitStructs.Error.INVALID_HOURS, () -> manager.run(new UnitUpdate()
                .withUnitId(unitId)
                .withFields(new UnitFields("Loja Centro", 0L, badDay, List.of()))));
        assertFails(UnitStructs.Error.INVALID_HOURS, () -> manager.run(new UnitUpdate()
                .withUnitId(unitId)
                .withFields(new UnitFields("Loja Centro", 0L, hours.subList(0, 6), List.of()))));
        assertFails(UnitStructs.Error.INVALID_NAME, () -> manager.run(new UnitUpdate()
                .withUnitId(unitId)
                .withFields(new UnitFields("L", 0L, hours, List.of()))));
        assertFails(UnitStructs.Error.INVALID_GOAL, () -> manager.run(new UnitUpdate()
                .withUnitId(unitId)
                .withFields(new UnitFields("Loja Centro", -1L, hours, List.of()))));
        assertFails(UnitStructs.Error.INVALID_HOLIDAY, () -> manager.run(new UnitUpdate()
                .withUnitId(unitId)
                .withFields(new UnitFields("Loja Centro", 0L, hours, List.of("25/12")))));
        assertFails(UnitStructs.Error.UNIT_NOT_FOUND, () -> manager.run(new UnitGet().withUnitId(999_999L)));

        // only a manager saves one
        var frontDesk = as("bruno", "petshop");
        var brunoUnit = user(frontDesk, "bruno").unitIds()
                .get(0);
        frontDesk.run(new UnitGet().withUnitId(brunoUnit));
        assertFails(Api.Error.FORBIDDEN, () -> frontDesk.run(new UnitUpdate()
                .withUnitId(brunoUnit)
                .withFields(new UnitFields("Loja", 0L, hours, List.of()))));
    }

    @Test
    public void aUser_registeredChangedAndDeleted_byTheRules() {
        var manager = as("ana", "petshop");
        var units = user(manager, "ana").unitIds();
        var created = manager.run(new UserCreate().withFields(new UserFields("Fábio Nunes", "Fabio.N", Profile.GROOMER,
                List.of(units.get(0), units.get(0)), null)))
                .user();
        assertEquals("fabio.n", created.login());
        assertEquals(List.of(units.get(0)), created.unitIds());
        assertFails(UserStructs.Error.LOGIN_TAKEN, () -> manager.run(new UserCreate().withFields(new UserFields(
                "Outro", "fabio.n", Profile.GROOMER, List.of(units.get(0)), null))));
        assertFails(UserStructs.Error.INVALID_LOGIN, () -> manager.run(new UserCreate().withFields(new UserFields(
                "Outro Nome", "a b", Profile.GROOMER, List.of(units.get(0)), null))));
        assertFails(UserStructs.Error.INVALID_PROFILE, () -> manager.run(new UserCreate().withFields(new UserFields(
                "Outro Nome", "outro", null, List.of(units.get(0)), null))));
        assertFails(UserStructs.Error.INVALID_UNITS, () -> manager.run(new UserCreate().withFields(new UserFields(
                "Outro Nome", "outro", Profile.GROOMER, List.of(), null))));
        assertFails(UserStructs.Error.INVALID_PASSWORD, () -> manager.run(new UserCreate().withFields(
                new UserFields("Outro Nome", "outro", Profile.GROOMER, List.of(units.get(0)), "123"))));

        // the manager changes anyone; nobody their own profile
        var changed = manager.run(new UserUpdate()
                .withUserId(created.id())
                .withFields(new UserFields("Fábio Nunes Lima", null, Profile.CASHIER, units, "segredo1")))
                .user();
        assertEquals(Profile.CASHIER, changed.profile());
        assertEquals(units, changed.unitIds());
        var ana = user(manager, "ana");
        assertFails(UserStructs.Error.OWN_PROFILE, () -> manager.run(new UserUpdate()
                .withUserId(ana.id())
                .withFields(new UserFields(ana.name(), null, Profile.CASHIER, ana.unitIds(), null))));
        assertFails(UserStructs.Error.DELETE_SELF, () -> manager.run(new UserDelete().withUserId(ana.id())));

        // the user, signed in with the new password: their own name; not another's, nor their profile
        var fabio = as("fabio.n", "segredo1");
        var self = fabio.run(new UserUpdate()
                .withUserId(created.id())
                .withFields(new UserFields("Fábio N. Lima", null, Profile.MANAGER, List.of(), null)))
                .user();
        assertEquals("Fábio N. Lima", self.name());
        assertEquals("a cashier's profile and units stay", Profile.CASHIER, self.profile());
        assertEquals(units, self.unitIds());
        assertFails(UserStructs.Error.NOT_YOURSELF, () -> fabio.run(new UserUpdate()
                .withUserId(ana.id())
                .withFields(new UserFields("Ana", null, Profile.MANAGER, ana.unitIds(), null))));
        assertFails(Api.Error.FORBIDDEN, () -> fabio.run(new UserDelete().withUserId(ana.id())));

        // deleted, never with visits ahead
        var again = as("ana", "petshop");
        var carla = user(again, "carla");
        assertFails(UserStructs.Error.HAS_VISITS, () -> again.run(new UserDelete().withUserId(carla.id())));
        again.run(new UserDelete().withUserId(created.id()));
        assertFails(UserStructs.Error.USER_NOT_FOUND, () -> again.run(new UserGet().withUserId(created.id())));
    }
}
