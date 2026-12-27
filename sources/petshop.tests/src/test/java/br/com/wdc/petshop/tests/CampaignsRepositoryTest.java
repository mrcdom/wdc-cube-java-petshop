package br.com.wdc.petshop.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Consumer;

import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.domain.PetshopAmbient;
import br.com.wdc.petshop.domain.PetshopTransactions;
import br.com.wdc.petshop.domain.campaign.Campaign;
import br.com.wdc.petshop.domain.campaign.CampaignAudience;
import br.com.wdc.petshop.domain.campaign.CampaignCriteria;
import br.com.wdc.petshop.domain.campaign.CampaignRecipient;
import br.com.wdc.petshop.domain.campaign.CampaignRepository;
import br.com.wdc.petshop.domain.campaign.CampaignStatus;
import br.com.wdc.petshop.domain.customer.Customer;
import br.com.wdc.petshop.domain.customer.CustomerCriteria;
import br.com.wdc.petshop.domain.customer.CustomerRepository;
import br.com.wdc.petshop.domain.customer.CustomerSituation;
import br.com.wdc.petshop.domain.filerecord.FileRecord;
import br.com.wdc.petshop.domain.filerecord.FileRecordCriteria;
import br.com.wdc.petshop.domain.filerecord.FileRecordRepository;
import br.com.wdc.petshop.domain.user.User;

/** The campaigns and the file records over the seeded database. */
public class CampaignsRepositoryTest {

    private static final ProjectionValues PV = ProjectionValues.INSTANCE;

    private static TestServer server;

    private static LocalDate today;

    @BeforeClass
    public static void start() throws Exception {
        server = new TestServer();
        today = LocalDate.now();
    }

    @AfterClass
    public static void stop() throws Exception {
        server.close();
    }

    private static CampaignRepository campaigns(String language) {
        return CampaignRepository.BEAN.get()
                .with(PetshopAmbient.of(language, today));
    }

    private static void rolledBack(Consumer<Void> work) {
        PetshopTransactions.BEAN.get()
                .required(tx -> {
                    tx.setRollbackOnly();
                    work.accept(null);
                });
    }

    private static Campaign withRecipients() {
        return campaigns("en-US").newProjection()
                .withRecipientCount(PV.i32)
                .withRecipients(PV.singletonList(new CampaignRecipient().withPosition(PV.i32)
                        .withCustomer(new Customer().withId(PV.i64)), null));
    }

    // :: The audience

    @Test
    public void anAudience_isParsed_andUnknownKeysAreIgnored() {
        var audience = CampaignAudience.parse("species=dog; unit=3;marketing=1;situation=inactive;color=blue;unit=x");
        assertEquals("dog", audience.species());
        assertEquals("the last valid unit", 3L, audience.unitId()
                .longValue());
        assertTrue(audience.marketing());
        assertEquals(CustomerSituation.INACTIVE, audience.situation());
        var everyone = CampaignAudience.parse("");
        assertTrue(everyone.includes(2L, false, List.of(), () -> {
            throw new AssertionError("the situation is asked only when the audience has one");
        }));
        assertFalse(audience.includes(3L, true, List.of("cat"), () -> CustomerSituation.INACTIVE));
        assertTrue(audience.includes(3L, true, List.of("cat", "dog"), () -> CustomerSituation.INACTIVE));
    }

    // :: Campaigns

    @Test
    public void theSeededCampaigns_areInTheLanguage_andTheSentOnesHaveTheirRecipients() {
        assertEquals(12, campaigns("en-US").count(new CampaignCriteria()));
        var first = campaigns("pt-BR").fetchById(1L, withRecipients());
        assertEquals("Semana do banho: 20% off", first.title());
        assertTrue(first.html()
                .startsWith("<h2>Semana do banho"));
        assertEquals(CampaignStatus.SENT, first.status());
        assertEquals(1L, first.banner()
                .id()
                .longValue());
        assertEquals(first.recipients()
                .size(), first.recipientCount()
                        .intValue());
        assertTrue(first.recipientCount() > 0);

        var recipient = first.recipients()
                .get(0)
                .customer()
                .id();
        var customer = CustomerRepository.BEAN.get()
                .fetchById(recipient, null);
        assertTrue("the audience opted in", customer.marketing());

        for (var draft : campaigns("en-US").fetch(new CampaignCriteria().withStatus(CampaignStatus.DRAFT)
                .withProjection(withRecipients()), 0, 100)) {
            assertEquals(0, draft.recipientCount()
                    .intValue());
        }
        assertEquals(1, campaigns("en-US").count(new CampaignCriteria().withBannerId(4L)));
    }

    @Test
    public void theInactiveAudience_isOfInactiveCustomers() {
        var missYou = campaigns("en-US").fetchById(6L, withRecipients());
        assertEquals("marketing=1;situation=inactive", missYou.audienceFilter());
        var customers = CustomerRepository.BEAN.get();
        var inactive = customers.count(new CustomerCriteria().withSituation(CustomerSituation.INACTIVE));
        assertTrue(missYou.recipientCount() <= inactive);
    }

    @Test
    public void aCampaignsRecipients_areRewrittenWhenTheyChange_andGoWithIt() {
        rolledBack(ignored -> {
            var repo = campaigns("it-IT");
            var campaign = new Campaign().withTitle("Saldi")
                    .withHtml("<p>Saldi</p>")
                    .withAudienceFilter("unit=1")
                    .withStatus(CampaignStatus.DRAFT);
            assertTrue(repo.insert(campaign));
            var read = repo.fetchById(campaign.id(), withRecipients());
            assertNull("no banner", read.banner());
            assertEquals("a new one fills the default too", "Saldi", campaigns("en-US").fetchById(campaign.id(), null)
                    .title());
            var scheduled = repo.fetchById(campaign.id(), withRecipients())
                    .withStatus(CampaignStatus.SCHEDULED)
                    .withRecipients(List.of(new CampaignRecipient().withCustomer(new Customer().withId(1L)),
                            new CampaignRecipient().withCustomer(new Customer().withId(2L))));
            assertTrue(repo.update(scheduled, read, withRecipients()));
            var after = repo.fetchById(campaign.id(), withRecipients());
            assertEquals(CampaignStatus.SCHEDULED, after.status());
            assertEquals(2, after.recipientCount()
                    .intValue());
            assertEquals(1, repo.delete(new CampaignCriteria().withCampaignId(campaign.id())));
        });
    }

    // :: File records

    @Test
    public void aFileRecord_isWritten_andReadBack() {
        rolledBack(ignored -> {
            var files = FileRecordRepository.BEAN.get();
            assertEquals("the seed stores none", 0, files.count(new FileRecordCriteria()));
            var file = new FileRecord().withName("rex.png")
                    .withType("image/png")
                    .withSize(2048)
                    .withCreatedAt(LocalDateTime.of(2026, 1, 2, 10, 0))
                    .withUser(new User().withId(1L));
            assertTrue(files.insert(file));
            var read = files.fetchById(file.id(), null);
            assertEquals("rex.png", read.name());
            assertEquals(1L, read.user()
                    .id()
                    .longValue());
            assertEquals(1, files.delete(new FileRecordCriteria().withFileId(file.id())));
        });
    }
}
