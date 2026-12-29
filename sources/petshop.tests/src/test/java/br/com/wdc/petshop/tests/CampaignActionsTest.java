package br.com.wdc.petshop.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.util.List;

import br.com.wdc.framework.api.ActionRunner;
import br.com.wdc.framework.api.Api;
import br.com.wdc.framework.api.ApiError;
import br.com.wdc.framework.api.ApiException;
import br.com.wdc.petshop.api.campaign.CampaignAudienceCount;
import br.com.wdc.petshop.api.campaign.CampaignBannerGet;
import br.com.wdc.petshop.api.campaign.CampaignCreate;
import br.com.wdc.petshop.api.campaign.CampaignDelete;
import br.com.wdc.petshop.api.campaign.CampaignGet;
import br.com.wdc.petshop.api.campaign.CampaignQuery;
import br.com.wdc.petshop.api.campaign.CampaignStructs;
import br.com.wdc.petshop.api.campaign.CampaignStructs.Audience;
import br.com.wdc.petshop.api.campaign.CampaignStructs.CampaignFields;
import br.com.wdc.petshop.api.campaign.CampaignStructs.CampaignStatus;
import br.com.wdc.petshop.api.campaign.CampaignUpdate;
import br.com.wdc.petshop.presentation.presenter.account.signin.SignInScope;
import org.junit.After;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

/** The campaigns' actions (subject {@code campaign}): the list, the save, the audience, the rules of a sent one. */
public class CampaignActionsTest {

    /** The dogs' owners who take e-mail. */
    private static final Audience DOG_OWNERS_BY_EMAIL = new Audience("dog", null, true, null);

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
    public void theSeededBanners_areDrawn_andAnEditKeepsThem() {
        var manager = as("ana");
        var scheduled = manager.run(new CampaignQuery().withStatus(CampaignStatus.SCHEDULED))
                .page()
                .items()
                .get(0);
        // the demonstration's banner: a key that names no file, drawn
        assertNotNull(scheduled.bannerId());
        assertNull(scheduled.banner());
        var image = new String(manager.run(new CampaignBannerGet().withCampaignId(scheduled.id()))
                .image(), java.nio.charset.StandardCharsets.UTF_8);
        assertTrue(image.startsWith("<svg "));
        assertTrue(image.contains("viewBox=\"0 0 800 240\""));
        assertTrue(image.contains("Patas &amp; Cia"));
        assertEquals("the same campaign, the same drawing", image, new String(manager.run(new CampaignBannerGet()
                .withCampaignId(scheduled.id()))
                .image(), java.nio.charset.StandardCharsets.UTF_8));
        assertFails(CampaignStructs.Error.CAMPAIGN_NOT_FOUND, () -> manager.run(new CampaignBannerGet()
                .withCampaignId(999_999L)));

        // an edit that keeps its banner keeps the key, though it names no file; another key must name one
        var row = manager.run(new CampaignGet().withCampaignId(scheduled.id()))
                .campaign();
        var saved = manager.run(new CampaignUpdate()
                .withCampaignId(row.id())
                .withFields(new CampaignFields(row.title(), row.html(), row.audience(), CampaignStatus.SCHEDULED, row
                        .bannerId())))
                .campaign();
        assertEquals(scheduled.bannerId(), saved.bannerId());
        assertFails(CampaignStructs.Error.BANNER_MISSING, () -> manager.run(new CampaignUpdate()
                .withCampaignId(row
                        .id())
                .withFields(new CampaignFields(row.title(), row.html(), row.audience(), CampaignStatus.SCHEDULED,
                        999_999_999L))));
    }

    @Test
    public void aCampaign_draftedScheduledAndDeleted_itsAudienceCounted() {
        var manager = as("ana");
        var first = manager.run(new CampaignQuery())
                .page();
        var all = first.items();
        assertFalse(all.isEmpty());
        assertEquals("the first page", 0, first.page()
                .intValue());
        assertEquals("every seeded campaign fits a page", first.totalItems()
                .intValue(), all.size());
        // a page of one: as many pages as campaigns, and past the last, the last
        var past = manager.run(new CampaignQuery()
                .withPage(99)
                .withSize(1))
                .page();
        assertEquals(first.totalItems(), past.totalPages());
        assertEquals(past.totalPages() - 1, past.page()
                .intValue());
        assertEquals(1, past.items()
                .size());
        var sent = all.stream()
                .filter(campaign -> campaign.status() == CampaignStatus.SENT)
                .findFirst()
                .orElseThrow();
        assertTrue(sent.recipientCount() > 0);
        assertTrue(manager.run(new CampaignQuery().withStatus(CampaignStatus.DRAFT))
                .page()
                .items()
                .stream()
                .allMatch(campaign -> campaign.status() == CampaignStatus.DRAFT));

        // a draft: no recipients; the e-mail sanitized
        var draft = manager.run(new CampaignCreate().withFields(new CampaignFields("Banho de verão",
                "<p>Olá!<script>alert(1)</script></p>", DOG_OWNERS_BY_EMAIL, null, null)))
                .campaign();
        assertEquals(CampaignStatus.DRAFT, draft.status());
        assertEquals(0, draft.recipientCount()
                .intValue());
        assertFalse(draft.html()
                .contains("script"));
        assertNull(draft.banner());

        // its audience: the dogs' owners who take e-mail
        assertEquals(DOG_OWNERS_BY_EMAIL, draft.audience());
        var preview = manager.run(new CampaignAudienceCount().withAudience(draft.audience()))
                .preview();
        assertTrue(preview.total() > 0);
        assertTrue(preview.sample()
                .size() <= CampaignStructs.SAMPLE);
        assertTrue(preview.sample()
                .stream()
                .allMatch(customer -> Boolean.TRUE.equals(customer.marketing())));
        var wider = manager.run(new CampaignAudienceCount().withAudience(new Audience("dog", null, false, null)))
                .preview();
        assertTrue(wider.total() >= preview.total());

        // scheduled: the recipients fixed
        var scheduled = manager.run(new CampaignUpdate()
                .withCampaignId(draft.id())
                .withFields(new CampaignFields("Banho de verão", draft.html(), DOG_OWNERS_BY_EMAIL,
                        CampaignStatus.SCHEDULED,
                        sent.banner() == null ? null
                                : sent.banner()
                                        .id())))
                .campaign();
        assertEquals(CampaignStatus.SCHEDULED, scheduled.status());
        assertEquals(preview.total(), scheduled.recipientCount());
        assertEquals(manager.run(new CampaignGet().withCampaignId(draft.id()))
                .campaign(), scheduled);

        // the rules
        assertFails(CampaignStructs.Error.INVALID_TITLE, () -> manager.run(new CampaignCreate().withFields(
                new CampaignFields("Oi", "", null, null, null))));
        assertFails(CampaignStructs.Error.INVALID_STATUS, () -> manager.run(new CampaignCreate().withFields(
                new CampaignFields("Enviada já", "", null, CampaignStatus.SENT, null))));
        for (var unknown : List.of(new Audience("unicorn", null, false, null), new Audience(null, 999_999L, false,
                null))) {
            assertFails(CampaignStructs.Error.INVALID_AUDIENCE, () -> manager.run(new CampaignCreate().withFields(
                    new CampaignFields("Para ninguém", "", unknown, null, null))));
            assertFails(CampaignStructs.Error.INVALID_AUDIENCE, () -> manager.run(new CampaignAudienceCount()
                    .withAudience(unknown)));
        }
        assertFails(CampaignStructs.Error.BANNER_MISSING, () -> manager.run(new CampaignCreate().withFields(
                new CampaignFields("Com banner", "", null, null, 999_999_999L))));
        assertFails(CampaignStructs.Error.SENT_READ_ONLY, () -> manager.run(new CampaignUpdate()
                .withCampaignId(sent
                        .id())
                .withFields(new CampaignFields("Outro título", "", null, null, null))));
        assertFails(CampaignStructs.Error.SENT_DELETE, () -> manager.run(new CampaignDelete().withCampaignId(sent
                .id())));
        assertFails(Api.Error.FORBIDDEN, () -> as("bruno").run(new CampaignCreate().withFields(new CampaignFields(
                "Da recepção", "", null, null, null))));

        var again = as("ana");
        again.run(new CampaignDelete().withCampaignId(draft.id()));
        assertFails(CampaignStructs.Error.CAMPAIGN_NOT_FOUND, () -> again.run(new CampaignGet().withCampaignId(draft
                .id())));
    }
}
