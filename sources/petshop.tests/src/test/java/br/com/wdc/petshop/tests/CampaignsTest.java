package br.com.wdc.petshop.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import br.com.wdc.framework.cube.ConfirmScope;
import br.com.wdc.petshop.api.campaign.CampaignStructs.CampaignStatus;
import br.com.wdc.petshop.presentation.presenter.account.signin.SignInScope;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedScope;
import br.com.wdc.petshop.presentation.presenter.restricted.campaigns.CampaignsKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.campaigns.CampaignsScope;
import br.com.wdc.petshop.presentation.presenter.restricted.campaigns.editor.CampaignEditorScope;
import br.com.wdc.petshop.presentation.presenter.restricted.campaigns.editor.CampaignEditorTab;
import org.junit.After;
import org.junit.AfterClass;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

/** The campaigns' list and editor, on a test host over a server of their own. */
public class CampaignsTest {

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
    public void theList_byStatus_andACampaignDraftedScheduledAndDeleted() {
        this.app.flip("campaigns");
        assertSame(CampaignsKeys.PLACE, this.app.lastPlace());
        var list = list();
        var all = list.rows.get()
                .size();
        assertTrue(all > 0);
        assertEquals(4, list.units.get()
                .size());
        list.onFilter.run(CampaignStatus.SENT);
        assertEquals("campaigns?cm-status=sent", address());
        assertTrue(list.rows.get()
                .stream()
                .allMatch(row -> row.status == CampaignStatus.SENT));
        list.onFilter.run(null);
        assertEquals(all, list.rows.get()
                .size());

        // a sent one: read only
        var sent = list.rows.get()
                .stream()
                .filter(row -> row.status == CampaignStatus.SENT)
                .findFirst()
                .orElseThrow();
        list.onOpen.run(sent.id);
        var editor = editor();
        assertEquals(sent.title, editor.subject.get());
        editor.onSyncSubject.run("Outro título");
        editor.onSave.run();
        assertNull("read only: nothing saved", editor.message.get());
        editor.onClose.run();
        assertNull(this.app.getRootScope().modal.get());

        // a new one
        list.onNew.run();
        editor = editor();
        assertNull(editor.campaignId.get());
        assertTrue(editor.marketing.get());
        editor.onSyncSubject.run("Oi");
        editor.onSave.run();
        assertTrue(editor.messageIsError.get());
        editor.onSyncSubject.run("Tosa de inverno");
        editor.onSpecies.run("cat");
        editor.onSave.run();
        assertFalse(editor.messageIsError.get());
        var id = editor.campaignId.get();
        assertNotNull(id);
        assertTrue(address(), address().contains("ed-campaign=" + id));
        assertEquals("the list was told", all + 1, list.rows.get()
                .size());

        // its audience, the test
        editor.onSelectTab.run(CampaignEditorTab.AUDIENCE);
        assertTrue(address().contains("ed-tab=audience"));
        editor.onCalculate.run();
        assertTrue(editor.audienceTotal.get() > 0);
        assertFalse(editor.recipients.get()
                .isEmpty());
        editor.onSendTest.run();
        assertTrue("no one picked", editor.messageIsError.get());
        editor.onToggleTest.run(editor.recipients.get()
                .get(0).id);
        editor.onSendTest.run();
        assertFalse(editor.messageIsError.get());

        // scheduled
        editor.onSchedule.run();
        assertEquals(CampaignStatus.SCHEDULED, editor.status.get());
        assertFalse(editor.messageIsError.get());

        // deleted once confirmed
        editor.onDelete.run();
        var confirm = (ConfirmScope<?>) this.app.getRootScope().dialog.get();
        confirm.onYes.run();
        assertNull(this.app.getRootScope().modal.get());
        assertEquals(all, list.rows.get()
                .size());
    }

    private CampaignsScope list() {
        return (CampaignsScope) ((RestrictedScope) this.app.content()).content.get();
    }

    private CampaignEditorScope editor() {
        return (CampaignEditorScope) this.app.getRootScope().modal.get();
    }

    private String address() {
        return this.app.host.history()
                .current();
    }
}
