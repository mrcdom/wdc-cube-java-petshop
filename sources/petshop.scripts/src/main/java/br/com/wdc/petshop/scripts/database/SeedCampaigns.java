package br.com.wdc.petshop.scripts.database;

import static br.com.wdc.petshop.persistence.scheme.Tables.EN_CAMPAIGN;
import static br.com.wdc.petshop.persistence.scheme.Tables.EN_CAMPAIGN_RECIPIENT;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.jooq.DSLContext;

import br.com.wdc.petshop.domain.campaign.CampaignAudience;
import br.com.wdc.petshop.domain.customer.CustomerSituation;
import br.com.wdc.petshop.scripts.database.SeedData.Text;

/**
 * The twelve campaigns; the sent and the scheduled ones carry the recipients of their audience, by each customer's last
 * activity (a visit not cancelled, or a sale) up to the anchor. The TypeScript seed's {@code campaigns.ts}, and the
 * last activity its {@code generate.ts} computes.
 */
final class SeedCampaigns {

    /**
     * A campaign; its audience as the TypeScript seed writes it ({@code audienceFilter}, which the golden file holds)
     * and as the database keeps it ({@code audience}).
     */
    record Campaign(long id, Text title, Text html, long bannerId, String audienceFilter, CampaignAudience audience,
            String status, List<Long> recipientIds) {
    }

    private record Def(Text title, String filter, String status, Text lead) {
    }

    private static final List<Def> DEFS = List.of(
            new Def(new Text("Bath week: 20% off", "Semana do banho: 20% off", "Settimana del bagno: 20% di sconto"),
                    "species=dog;marketing=1", "sent",
                    new Text("Your dog deserves a great bath. This week, 20% off all baths.",
                            "Seu cão merece um banho caprichado. Nesta semana, 20% de desconto em banhos.",
                            "Il tuo cane merita un bagno coi fiocchi. Questa settimana, 20% di sconto sui bagni.")),
            new Def(new Text("Rabies vaccination", "Vacinação antirrábica", "Vaccinazione antirabbica"), "marketing=1",
                    "sent",
                    new Text("Vaccination drive: protect the ones you love. Book now.",
                            "Campanha de vacinação: proteja quem você ama. Agende já.",
                            "Campagna di vaccinazione: proteggi chi ami. Prenota subito.")),
            new Def(new Text("Cats: feline checkup", "Gatos: check-up felino", "Gatti: check-up felino"),
                    "species=cat;marketing=1", "sent",
                    new Text("Cats hide their symptoms. A yearly checkup makes all the difference.",
                            "Gatos escondem sintomas. Um check-up anual faz toda a diferença.",
                            "I gatti nascondono i sintomi. Un check-up annuale fa la differenza.")),
            new Def(new Text("Pet hotel grand opening — Curitiba", "Inauguração do hotel pet — Curitiba",
                    "Inaugurazione del pet hotel — Curitiba"), "unit=3;marketing=1", "sent",
                    new Text("Our pet hotel in Curitiba is open! First night 30% off.",
                            "Nosso hotel pet em Curitiba abriu! Primeira diária com 30% off.",
                            "Il nostro pet hotel a Curitiba ha aperto! Prima notte con il 30% di sconto.")),
            new Def(new Text("Premium food: buy 3, pay for 2", "Ração premium: leve 3, pague 2",
                    "Cibo premium: prendi 3, paghi 2"), "marketing=1", "sent",
                    new Text("Selected premium pet foods on special offer.",
                            "Rações premium selecionadas com condição especial.",
                            "Alimenti premium selezionati a condizioni speciali.")),
            new Def(new Text("We miss you!", "Saudade de você!", "Ci manchi!"), "marketing=1;situation=inactive",
                    "scheduled",
                    new Text("It's been a while. Come back and get a free nail trim.",
                            "Faz tempo que não nos vemos. Volte e ganhe um corte de unhas.",
                            "È da tanto che non ci vediamo. Torna a trovarci e ricevi un taglio unghie in omaggio.")),
            new Def(new Text("Summer flea protection", "Antipulgas de verão", "Antipulci estivo"),
                    "species=dog;marketing=1", "scheduled",
                    new Text("Summer is here, and so are the fleas. Protection at a discount.",
                            "Verão chegou, e com ele as pulgas. Proteção com desconto.",
                            "L'estate è arrivata, e con lei le pulci. Protezione scontata.")),
            new Def(new Text("Birds: what's new in feeding", "Aves: novidades em alimentação",
                    "Uccelli: novità nell’alimentazione"), "species=bird;marketing=1", "scheduled",
                    new Text("New seed mixes for cockatiels and parakeets just arrived.",
                            "Chegaram as novas misturas de sementes para calopsitas e periquitos.",
                            "Sono arrivati i nuovi mix di semi per calopsiti e pappagallini.")),
            new Def(new Text("Full spa in Belo Horizonte", "Spa completo em Belo Horizonte",
                    "Spa completa a Belo Horizonte"), "unit=4;marketing=1", "draft",
                    new Text("Conditioning, soaking tub bath and lots of love.",
                            "Hidratação, banho de ofurô e muito carinho.",
                            "Trattamento idratante, bagno in vasca ofurô e tante coccole.")),
            new Def(new Text("Loyalty program", "Programa de fidelidade", "Programma fedeltà"), "marketing=1",
                    "draft",
                    new Text("Every 10 baths, one is free. Check out the program.",
                            "A cada 10 banhos, um grátis. Conheça o programa.",
                            "Ogni 10 bagni, uno è gratis. Scopri il programma.")),
            new Def(new Text("Adoption fair", "Feira de adoção", "Giornata delle adozioni"), "", "draft",
                    new Text("This Saturday, adoption fair with partner rescue groups at all our stores.",
                            "Neste sábado, feira de adoção com ONGs parceiras em todas as unidades.",
                            "Questo sabato, giornata delle adozioni con le associazioni partner in tutti i negozi.")),
            new Def(new Text("Aquariums: starter kit", "Aquarismo: kit iniciante", "Acquari: kit per principianti"),
                    "marketing=1", "draft",
                    new Text("Start your aquarium with guidance from people who know.",
                            "Comece seu aquário com orientação de quem entende.",
                            "Inizia il tuo acquario con i consigli di chi se ne intende.")));

    private static final Text NEAR_YOU = new Text(
            "Patas &amp; Cia — near you, in São Paulo, Campinas, Curitiba and Belo Horizonte.",
            "Patas &amp; Cia — perto de você, em São Paulo, Campinas, Curitiba e Belo Horizonte.",
            "Patas &amp; Cia — vicino a te, a São Paulo, Campinas, Curitiba e Belo Horizonte.");

    /**
     * The campaigns, the audiences over the customers ({@code balances}: after the sales) with their pets, and each
     * customer's last activity up to the anchor: a visit not cancelled of one of their pets, or a sale to them.
     */
    static List<Campaign> generate(SeedContext ctx, SeedPeople.People people, List<SeedSchedule.Visit> visits,
            List<SeedSales.Sale> sales, Map<Long, Integer> balances) {
        var today = ctx.anchor()
                .toEpochDay();
        var last = lastActivity(people, visits, sales, today);
        var speciesOf = new HashMap<Long, List<String>>();
        for (var pet : people.pets()) {
            speciesOf.computeIfAbsent(pet.customerId(), _ -> new ArrayList<>())
                    .add(pet.speciesId());
        }
        var campaigns = new ArrayList<Campaign>();
        for (var index = 0; index < DEFS.size(); index++) {
            var def = DEFS.get(index);
            var audience = audienceOf(def.filter());
            List<Long> recipients = "draft".equals(def.status()) ? List.of()
                    : recipientsOf(audience, people, balances, speciesOf, last, today);
            var html = new Text(html(def, "en"), html(def, "pt"), html(def, "it"));
            campaigns.add(
                    new Campaign(index + 1L, def.title(), html, index + 1L, def.filter(), audience, def.status(), List
                            .copyOf(recipients)));
        }
        return List.copyOf(campaigns);
    }

    /** Each customer's last day of activity: a visit not cancelled of one of their pets, or a sale to them. */
    private static Map<Long, Long> lastActivity(SeedPeople.People people, List<SeedSchedule.Visit> visits,
            List<SeedSales.Sale> sales, long today) {
        var ownerOf = new HashMap<Long, Long>();
        people.pets()
                .forEach(pet -> ownerOf.put(pet.id(), pet.customerId()));
        var last = new HashMap<Long, Long>();
        for (var visit : visits) {
            if (!"cancelled".equals(visit.status())) {
                touch(last, ownerOf.get(visit.petId()), visit.start()
                        .toLocalDate()
                        .toEpochDay(), today);
            }
        }
        for (var sale : sales) {
            if (sale.customerId() != null) {
                touch(last, sale.customerId(), sale.at()
                        .toLocalDate()
                        .toEpochDay(), today);
            }
        }
        return last;
    }

    /** The customers an audience takes, by id, in the customers' order. */
    private static List<Long> recipientsOf(CampaignAudience audience, SeedPeople.People people,
            Map<Long, Integer> balances, Map<Long, List<String>> speciesOf, Map<Long, Long> last, long today) {
        var recipients = new ArrayList<Long>();
        for (var customer : people.customers()) {
            var balance = balances.get(customer.id());
            if (audience.includes(customer.unitId(), customer.marketing(), speciesOf.getOrDefault(customer.id(), List
                    .of()),
                    () -> CustomerSituation.of(balance, last.get(customer.id()), today, customer.createdAt()
                            .toLocalDate()
                            .toEpochDay()))) {
                recipients.add(customer.id());
            }
        }
        return recipients;
    }

    /**
     * An audience as the TypeScript seed writes it, {@code key=value;key=value} ({@code species}, {@code unit},
     * {@code marketing=1}, {@code situation}): the seed's own text, read here alone.
     */
    static CampaignAudience audienceOf(String text) {
        String species = null;
        Long unitId = null;
        var marketing = false;
        CustomerSituation situation = null;
        for (var part : text.split(";")) {
            var pair = part.split("=", 2);
            if (pair.length < 2) {
                continue;
            }
            var value = pair[1].strip();
            switch (pair[0].strip()) {
            case "species" -> species = value;
            case "unit" -> unitId = Long.valueOf(value);
            case "marketing" -> marketing = "1".equals(value);
            case "situation" -> situation = CustomerSituation.valueOf(value.toUpperCase(Locale.ROOT));
            default -> throw new IllegalArgumentException("an audience's part the seed does not write: " + part);
            }
        }
        return new CampaignAudience(species, unitId, marketing, situation);
    }

    private static void touch(Map<Long, Long> last, long customerId, long day, long today) {
        if (day <= today && day > last.getOrDefault(customerId, Long.MIN_VALUE)) {
            last.put(customerId, day);
        }
    }

    private static String of(Text text, String language) {
        return switch (language) {
        case "pt" -> text.pt();
        case "it" -> text.it();
        default -> text.en();
        };
    }

    private static String html(Def def, String language) {
        return "<h2>" + of(def.title(), language) + "</h2><p>" + of(def.lead(), language) + "</p><p>" + of(NEAR_YOU,
                language) + "</p>";
    }

    // :: Loading

    /** Loads the campaigns and their recipients; answers the count of the campaigns. */
    static int load(DSLContext dsl, List<Campaign> campaigns) {
        var c = EN_CAMPAIGN;
        SeedLoad.rows(dsl, c, List.of(c.ID, c.TITLE, c.TITLE_PT, c.TITLE_IT, c.HTML, c.HTML_PT, c.HTML_IT,
                c.BANNER_ID, c.AUDIENCE_SPECIES_ID, c.AUDIENCE_UNIT_ID, c.AUDIENCE_MARKETING, c.AUDIENCE_SITUATION,
                c.STATUS), campaigns,
                row -> Arrays.asList(row.id(), row.title()
                        .en(),
                        row.title()
                                .pt(),
                        row.title()
                                .it(),
                        row.html()
                                .en(),
                        row.html()
                                .pt(),
                        row.html()
                                .it(),
                        row.bannerId(), row.audience()
                                .speciesId(),
                        row.audience()
                                .unitId(),
                        row.audience()
                                .marketing(),
                        row.audience()
                                .situation() == null ? null
                                        : row.audience()
                                                .situation()
                                                .name(),
                        row.status()
                                .toUpperCase(Locale.ROOT)));
        var recipients = new ArrayList<Object[]>();
        for (var campaign : campaigns) {
            for (var i = 0; i < campaign.recipientIds()
                    .size(); i++) {
                recipients.add(new Object[] { campaign.id(), i + 1, campaign.recipientIds()
                        .get(i) });
            }
        }
        var r = EN_CAMPAIGN_RECIPIENT;
        SeedLoad.rows(dsl, r, List.of(r.CAMPAIGN_ID, r.POSITION, r.CUSTOMER_ID), recipients, Arrays::asList);
        SeedLoad.sequenceAfter(dsl, "sq_campaign", "en_campaign");
        // the banners' keys name no file (the TypeScript seed drew them; so do the actions): the files' keys go
        // on after them, so no file sent later becomes a campaign's banner by chance
        dsl.execute("SELECT setval('sq_file', GREATEST(1, (SELECT coalesce(max(banner_id), 0) FROM en_campaign)))");
        return campaigns.size();
    }
}
