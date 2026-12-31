package br.com.wdc.petshop.tests;

import static br.com.wdc.framework.domain.projection.ProjectionValues.PV;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Consumer;

import br.com.wdc.framework.domain.criteria.Criterion;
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
import br.com.wdc.petshop.domain.pet.Pet;
import br.com.wdc.petshop.domain.species.Species;
import br.com.wdc.petshop.domain.unit.Unit;
import br.com.wdc.petshop.domain.user.User;
import br.com.wdc.petshop.i18n.PetshopMessages.Language;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

/** The campaigns and the file records over the seeded database. */
public class CampaignsRepositoryTest {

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

    private static CampaignRepository campaigns(Language language) {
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
        return campaigns(Language.EN_US).newProjection()
                .withRecipientCount(PV.i32)
                .withRecipients(PV.singletonList(new CampaignRecipient()
                        .withPosition(PV.i32)
                        .withCustomer(new Customer().withId(PV.i64)), null));
    }

    // :: The audience

    @Test
    public void anAudience_reachesInTheDatabase_whomItIncludes() {
        var ambient = PetshopAmbient.of(Language.EN_US, today);
        var customers = CustomerRepository.BEAN.get()
                .with(ambient);
        var projection = new Customer()
                .withId(PV.i64)
                .withUnit(new Unit().withId(PV.i64))
                .withMarketing(PV.bool)
                .withSituation(CustomerSituation.ACTIVE)
                .withPets(PV.singletonList(new Pet().withSpecies(new Species().withId(PV.str)), null));
        var everyone = TestRows
                .all((offset, limit) -> customers.fetch(new CustomerCriteria().withProjection(projection), offset,
                        limit));
        for (var audience : List.of(CampaignAudience.EVERYONE, new CampaignAudience("dog", null, true, null),
                new CampaignAudience("cat", 3L, false, null), new CampaignAudience(null, 1L, true,
                        CustomerSituation.INACTIVE),
                new CampaignAudience("bird", 2L, true, CustomerSituation.ACTIVE))) {
            var included = everyone.stream()
                    .filter(customer -> audience.includes(customer.unit()
                            .id(), customer.marketing(),
                            customer.pets()
                                    .stream()
                                    .map(pet -> pet.species()
                                            .id())
                                    .toList(),
                            customer::situation))
                    .map(Customer::id)
                    .toList();
            var reached = TestRows.all((offset, limit) -> customers.fetch(audience.customers()
                    .withProjection(new Customer().withId(PV.i64)), offset, limit))
                    .stream()
                    .map(Customer::id)
                    .toList();
            assertEquals(audience.toString(), included, reached);
            if (audience.unitId() == null) {
                assertFalse("an audience of every unit reaches someone: " + audience, reached.isEmpty());
            }
        }
        assertEquals("every customer", everyone.size(), customers.count(CampaignAudience.EVERYONE.customers()));
    }

    // :: Campaigns

    @Test
    public void theSeededCampaigns_areInTheLanguage_andTheSentOnesHaveTheirRecipients() {
        assertEquals(12, campaigns(Language.EN_US).count(new CampaignCriteria()));
        var first = campaigns(Language.PT_BR).fetchById(1L, withRecipients());
        assertEquals("Semana do banho: 20% off", first.title());
        assertTrue(first.html()
                .startsWith("<h2>Semana do banho"));
        assertEquals(CampaignStatus.SENT, first.status());
        assertEquals(1L, first.banner()
                .id()
                .longValue());
        assertEquals(first.recipients()
                .size(),
                first.recipientCount()
                        .intValue());
        assertTrue(first.recipientCount() > 0);

        var recipient = first.recipients()
                .get(0)
                .customer()
                .id();
        var customer = CustomerRepository.BEAN.get()
                .fetchById(recipient, null);
        assertTrue("the audience opted in", customer.marketing());

        for (var draft : campaigns(Language.EN_US).fetch(new CampaignCriteria()
                .withStatus(CampaignStatus.DRAFT)
                .withProjection(withRecipients()), 0, 100)) {
            assertEquals(0, draft.recipientCount()
                    .intValue());
        }
        assertEquals(1, campaigns(Language.EN_US).count(new CampaignCriteria().withBannerId(4L)));
    }

    @Test
    public void theInactiveAudience_isOfInactiveCustomers() {
        var missYou = campaigns(Language.EN_US).fetchById(6L, withRecipients());
        assertEquals(new CampaignAudience(null, null, true, CustomerSituation.INACTIVE), CampaignAudience.of(missYou));
        var customers = CustomerRepository.BEAN.get();
        var inactive = customers.count(new CustomerCriteria().withSituation(CustomerSituation.INACTIVE));
        assertTrue(missYou.recipientCount() <= inactive);
    }

    @Test
    public void aCampaignsRecipients_areRewrittenWhenTheyChange_andGoWithIt() {
        rolledBack(_ -> {
            var repo = campaigns(Language.IT_IT);
            var audience = new CampaignAudience("cat", 1L, true, CustomerSituation.DEBTOR);
            var campaign = audience.applyTo(new Campaign())
                    .withTitle("Saldi")
                    .withHtml("<p>Saldi</p>")
                    .withStatus(CampaignStatus.DRAFT);
            assertTrue(repo.insert(campaign));
            var read = repo.fetchById(campaign.id(), withRecipients());
            assertEquals("its audience, in its columns", audience, CampaignAudience.of(read));
            assertNull("no banner", read.banner());
            assertEquals("a new one fills the default too", "Saldi",
                    campaigns(Language.EN_US).fetchById(campaign.id(), null)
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

    @Test
    public void anAudiencesRecipients_areWrittenInTheDatabase_byKey_andNoneClearsThem() {
        rolledBack(_ -> {
            var repo = campaigns(Language.EN_US);
            var audience = new CampaignAudience("cat", 1L, false, null);
            var campaign = audience.applyTo(new Campaign())
                    .withTitle("Cats")
                    .withHtml("<p>Cats</p>")
                    .withStatus(CampaignStatus.SCHEDULED);
            assertTrue(repo.insert(campaign));
            var customers = CustomerRepository.BEAN.get()
                    .with(PetshopAmbient.of(Language.EN_US, today));
            var reached = customers.count(audience.customers());
            assertTrue("the seed has cats' owners at the unit", reached > 0);
            assertEquals("every customer it reaches", reached,
                    repo.writeRecipients(campaign.id(), audience.customers()));
            var read = repo.fetchById(campaign.id(), withRecipients());
            assertEquals(reached, read.recipientCount()
                    .intValue());
            var keys = read.recipients()
                    .stream()
                    .map(recipient -> recipient.customer()
                            .id())
                    .toList();
            assertEquals("by key", keys.stream()
                    .sorted()
                    .toList(), keys);
            assertEquals("numbered from one", 1, read.recipients()
                    .get(0)
                    .position()
                    .intValue());
            assertEquals("written again, the same", reached, repo.writeRecipients(campaign.id(), audience.customers()));
            assertEquals("none for a draft", 0, repo.writeRecipients(campaign.id(), null));
            assertEquals(0, repo.fetchById(campaign.id(), withRecipients())
                    .recipientCount()
                    .intValue());
        });
    }

    @Test
    public void theNewestCampaignsWithABanner_comeFirst_withinTheLimitAsked() {
        var repo = campaigns(Language.EN_US);
        var withBanner = new CampaignCriteria()
                .withBannerId(Criterion::isNotNull)
                .withProjection(new Campaign()
                        .withId(PV.i64)
                        .withBanner(new FileRecord().withId(PV.i64)));
        var all = repo.fetch(withBanner);
        assertTrue("the seed has campaigns with a banner", all.size() > 1);
        assertTrue(all.stream()
                .allMatch(campaign -> campaign.banner() != null && campaign.banner()
                        .id() != null));
        var newest = repo.fetch(withBanner.withOrderBy(CampaignCriteria.OrderBy.NEWEST_FIRST), 0, 1);
        assertEquals("the one of the largest key", all.stream()
                .mapToLong(Campaign::id)
                .max()
                .orElseThrow(),
                newest.get(0)
                        .id()
                        .longValue());
        assertEquals(1, newest.size());
    }

    // :: File records

    @Test
    public void aFileRecord_isWritten_andReadBack() {
        rolledBack(_ -> {
            var files = FileRecordRepository.BEAN.get();
            assertEquals("the seed stores none", 0, files.count(new FileRecordCriteria()));
            var file = new FileRecord()
                    .withName("rex.png")
                    .withType("image/png")
                    .withSize(2048)
                    .withCreatedAt(LocalDateTime.of(2026, 1, 2, 10, 0))
                    .withUser(new User().withId(1L));
            assertTrue(files.insert(file));
            assertTrue("past the demonstration's banners' keys", file.id() > 12);
            var read = files.fetchById(file.id(), null);
            assertEquals("rex.png", read.name());
            assertEquals(1L, read.user()
                    .id()
                    .longValue());
            assertEquals(1, files.delete(new FileRecordCriteria().withFileId(file.id())));
        });
    }
}
