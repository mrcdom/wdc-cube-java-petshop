package br.com.wdc.petshop.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.time.LocalDate;

import br.com.wdc.framework.cube.ConfirmScope;
import br.com.wdc.petshop.api.user.UserStructs.Profile;
import br.com.wdc.petshop.presentation.Appearances.FontFamily;
import br.com.wdc.petshop.presentation.Appearances.Theme;
import br.com.wdc.petshop.presentation.StorageKeys;
import br.com.wdc.petshop.presentation.presenter.account.signin.SignInScope;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedScope;
import br.com.wdc.petshop.presentation.presenter.restricted.settings.AppearanceSectionScope;
import br.com.wdc.petshop.presentation.presenter.restricted.settings.HoursSectionScope;
import br.com.wdc.petshop.presentation.presenter.restricted.settings.SettingsKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.settings.SettingsScope;
import br.com.wdc.petshop.presentation.presenter.restricted.settings.SettingsSection;
import br.com.wdc.petshop.presentation.presenter.restricted.settings.UnitSectionScope;
import br.com.wdc.petshop.presentation.presenter.restricted.settings.UsersSectionScope;
import br.com.wdc.petshop.presentation.presenter.restricted.settings.user.SettingsUserKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.settings.user.SettingsUserScope;
import org.junit.After;
import org.junit.AfterClass;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

/** The settings: the store's details, its hours, the users and their dialog, the appearance; on a test host. */
public class SettingsTest {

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
    public void theStoresDetailsAndHours_savedEachKeepingTheOther() {
        this.app.flip("settings");
        assertSame(SettingsKeys.PLACE, this.app.lastPlace());
        var screen = screen();
        assertEquals(SettingsSection.UNIT, screen.section.get());
        var unit = (UnitSectionScope) screen.unit.get();
        assertTrue(unit.ready.get());
        assertFalse(unit.name.get()
                .isEmpty());

        unit.name.input("X");
        unit.onSave.run();
        assertTrue(unit.messageIsError.get());
        unit.name.input("Patas Centro");
        unit.goal.input("abc");
        unit.onSave.run();
        assertTrue(unit.messageIsError.get());
        unit.goal.input("200,000.50"); // in the page's language, en-US
        unit.onSave.run();
        assertFalse(String.valueOf(unit.message.get()), unit.messageIsError.get());
        assertEquals("20000050", String.valueOf(this.app.actions()
                .run(new br.com.wdc.petshop.api.unit.UnitGet().withUnitId(this.app.getProfile()
                        .units()
                        .get(0)
                        .id()))
                .unit()
                .monthlyGoal()));
        assertTrue("the profile, read again", this.app.getProfile()
                .units()
                .stream()
                .anyMatch(each -> "Patas Centro".equals(each.name())));
        assertEquals("the screen's title follows", "Patas Centro", screen().unitName.get());

        // the hours: a day closed, one with its times the wrong way
        screen().onSelectSection.run(SettingsSection.HOURS);
        assertEquals("settings?cg-section=hours", address());
        var hours = (HoursSectionScope) screen().hours.get();
        assertEquals(7, hours.days.get()
                .size());
        hours.onSyncOpen.run(0, 0);
        assertFalse(hours.days.get()
                .get(0).open);
        hours.onSyncOpen.run(6, 1);
        hours.onSyncStart.run(6, "14:00");
        hours.onSyncEnd.run(6, "10:00");
        hours.onSave.run();
        assertTrue(hours.messageIsError.get());
        hours.onSyncEnd.run(6, "18:00");
        hours.onToggleHoliday.run(LocalDate.parse("2027-03-17"));
        // a text that is no day comes as none
        hours.onToggleHoliday.run(null);
        hours.onSave.run();
        assertFalse(String.valueOf(hours.message.get()), hours.messageIsError.get());
        assertTrue(hours.holidays.get()
                .contains("2027-03-17"));

        // the details' section, alive, kept what it showed; the hours' save kept the name
        screen().onSelectSection.run(SettingsSection.UNIT);
        assertSame(unit, screen().unit.get());
        assertEquals("Patas Centro", unit.name.get());
        var stored = this.app.actions()
                .run(new br.com.wdc.petshop.api.unit.UnitGet().withUnitId(this.app.getProfile()
                        .units()
                        .get(0)
                        .id()))
                .unit();
        assertEquals("Patas Centro", stored.name());
        assertNull(stored.hours()
                .get(0)
                .opensAt());
        assertEquals("14:00", stored.hours()
                .get(6)
                .opensAt());
    }

    @Test
    public void theUsers_registeredChangedAndDeletedInTheirDialog() {
        this.app.flip("settings?cg-section=users");
        var users = (UsersSectionScope) screen().users.get();
        var count = users.rows.get()
                .size();
        assertTrue(count >= 24);
        var ana = users.rows.get()
                .stream()
                .filter(row -> "ana".equals(row.login))
                .findFirst()
                .orElseThrow();
        assertEquals(4, ana.units.size());

        // a new one: the checks first, then the save
        users.onNewUser.run();
        assertSame(SettingsUserKeys.PLACE, this.app.lastPlace());
        var dialog = dialog();
        assertNull(dialog.userId.get());
        assertEquals("the first store, checked", 1, dialog.units.get()
                .stream()
                .filter(unit -> unit.checked)
                .count());
        dialog.name.input("Gil Souza");
        dialog.login.input("G S");
        dialog.onSave.run("");
        assertTrue(dialog.messageIsError.get());
        dialog.login.input("gil.souza");
        dialog.onProfile.run(Profile.GROOMER);
        var resets = dialog.passwordResets.get();
        dialog.onSave.run("abc");
        assertTrue("a short password", dialog.messageIsError.get());
        dialog.onSave.run("");
        assertFalse(String.valueOf(dialog.message.get()), dialog.messageIsError.get());
        assertTrue("the view clears the password it holds", dialog.passwordResets.get() > resets);
        var id = dialog.userId.get();
        assertNotNull(id);
        assertTrue(address(), address().contains("us-user=" + id));
        assertEquals("the list was told", count + 1, users.rows.get()
                .size());

        // the same login again
        users.onNewUser.run();
        dialog = dialog();
        dialog.name.input("Outro Gil");
        dialog.login.input("gil.souza");
        dialog.onSave.run("");
        assertTrue(dialog.messageIsError.get());
        dialog.onClose.run();
        assertNull(this.app.getRootScope().modal.get());

        // changed: a second store
        users.onOpenUser.run(id);
        dialog = dialog();
        assertEquals("Gil Souza", dialog.name.get());
        var second = dialog.units.get()
                .get(1).id;
        dialog.onUnit.run(second, 1);
        dialog.onSave.run("");
        assertFalse(dialog.messageIsError.get());
        assertEquals(2, users.rows.get()
                .stream()
                .filter(row -> id.equals(row.id))
                .findFirst()
                .orElseThrow().units.size());

        // oneself: no profile change, no deletion
        dialog.onClose.run();
        users.onOpenUser.run(ana.id);
        dialog = dialog();
        assertTrue(dialog.isSelf.get());
        dialog.onProfile.run(Profile.CASHIER);
        assertEquals(Profile.MANAGER, dialog.profile.get());
        dialog.onDelete.run();
        assertNull(this.app.getRootScope().dialog.get());
        dialog.onClose.run();

        // deleted once confirmed
        users.onOpenUser.run(id);
        dialog().onDelete.run();
        var confirm = (ConfirmScope<?>) this.app.getRootScope().dialog.get();
        confirm.onYes.run();
        assertNull(this.app.getRootScope().modal.get());
        assertEquals(count, users.rows.get()
                .size());
    }

    @Test
    public void theAppearance_keptInTheBrowserAndAppliedByThePage() {
        this.app.flip("settings?cg-section=appearance");
        var appearance = (AppearanceSectionScope) screen().appearance.get();
        assertEquals(Theme.LIGHT, appearance.theme.get());
        appearance.onTheme.run(Theme.DARK);
        appearance.onTheme.run(null);
        appearance.onFontSize.run(15);
        appearance.onFontFamily.run(FontFamily.GEORGIA);
        appearance.onLanguage.run("it-IT");
        assertEquals("waits for Apply", Theme.LIGHT, this.app.getRootScope().appearance.get().theme);
        appearance.onApply.run();
        var applied = this.app.getRootScope().appearance.get();
        assertEquals(Theme.DARK, applied.theme);
        assertEquals(15, (int) applied.fontSize);
        assertEquals("it-IT", applied.language);
        assertEquals("theme=dark;density=comfortable;size=15;family=georgia;language=it-IT", this.app
                .clientPersistentStore()
                .get(StorageKeys.APPEARANCE));

        appearance.onReset.run();
        assertEquals(Theme.LIGHT, this.app.getRootScope().appearance.get().theme);
        assertNull(this.app.clientPersistentStore()
                .get(StorageKeys.APPEARANCE));
    }

    private SettingsScope screen() {
        return (SettingsScope) ((RestrictedScope) this.app.content()).content.get();
    }

    private SettingsUserScope dialog() {
        return (SettingsUserScope) this.app.getRootScope().modal.get();
    }

    private String address() {
        return this.app.host.history()
                .current();
    }
}
