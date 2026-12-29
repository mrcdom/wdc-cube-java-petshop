package br.com.wdc.petshop.scripts.database;

import static org.junit.Assert.assertEquals;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;
import java.util.List;
import java.util.function.Function;

import org.junit.BeforeClass;
import org.junit.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * The Java seed generates what the TypeScript seed generates: for the golden record's anchor, each table's count,
 * digest and first lines are the TypeScript seed's ({@code seed-golden.json}, recorded from the TypeScript seed:
 * {@code docs/development.md}).
 */
public class SeedGoldenTest {

    private static final DateTimeFormatter MINUTE = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

    private static JsonObject golden;

    private static SeedPeople.People people;

    private static SeedSchedule.Schedule schedule;

    private static SeedCatalog.Catalog catalog;

    private static SeedOrders.Orders orders;

    private static SeedSales.Sales sales;

    private static List<SeedCampaigns.Campaign> campaigns;

    @BeforeClass
    public static void generate() throws Exception {
        try (var in = SeedGoldenTest.class.getResourceAsStream("/br/com/wdc/petshop/tests/seed-golden.json")) {
            golden = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8))
                    .getAsJsonObject();
        }
        var ctx = SeedContext.of(LocalDate.parse(golden.get("anchor")
                .getAsString()));
        people = SeedPeople.generate(ctx);
        schedule = SeedSchedule.generate(ctx, SeedSchedule.staff(), people);
        catalog = SeedCatalog.generate(ctx);
        orders = SeedOrders.generate(ctx, SeedSchedule.staff(), catalog);
        sales = SeedSales.generate(ctx, schedule.units(), SeedSchedule.staff(), people.customers(), catalog
                .products(), schedule.services(), SeedCatalog.popularity(ctx, catalog.products()));
        campaigns = SeedCampaigns.generate(ctx, people, schedule.visits(), sales.sales(), sales.balances());
    }

    @Test
    public void theCustomersAreTheTypeScriptSeeds() throws Exception {
        assertSame("customers", people.customers(), c -> String.join("|", String.valueOf(c.id()), c.name(), c.cpf(),
                String.join(",", c.phones()), c.email(), c.cep(), c.address(), opt(c.referredBy()),
                String.valueOf(c.marketing()), String.valueOf(c.balance()), MINUTE.format(c.createdAt()),
                String.valueOf(c.unitId())));
    }

    @Test
    public void thePetsAreTheTypeScriptSeeds() throws Exception {
        assertSame("pets", people.pets(), p -> String.join("|", String.valueOf(p.id()), String.valueOf(p.customerId()),
                p.name(), p.speciesId(), String.valueOf(p.breedId()), p.size(), p.sex(), p.coat()
                        .en(),
                p.coat()
                        .pt(),
                p.coat()
                        .it(),
                p.birth()
                        .toString(),
                String.valueOf(p.neutered()), String.join(",", p.weights()
                        .stream()
                        .map(w -> w.date() + ":" + w.grams())
                        .toList()),
                opt(p.fatherId()), opt(p.motherId()), p.allergies()
                        .en(),
                p.allergies()
                        .pt(),
                p.allergies()
                        .it()));
    }

    @Test
    public void theVaccinesAreTheTypeScriptSeeds() throws Exception {
        assertSame("vaccines", people.vaccines(), v -> String.join("|", String.valueOf(v.id()), String.valueOf(v
                .petId()), v.name()
                        .en(),
                v.name()
                        .pt(),
                v.name()
                        .it(),
                v.date()
                        .toString(),
                v.batch(), v.next()
                        .toString()));
    }

    @Test
    public void theUnitsHolidaysAreTheTypeScriptSeeds() throws Exception {
        assertSame("holidays", schedule.units(), u -> u.id() + "|" + String.join(",", u.holidays()
                .stream()
                .map(LocalDate::toString)
                .toList()));
    }

    @Test
    public void theServicesAreTheTypeScriptSeeds() throws Exception {
        assertSame("services", schedule.services(), s -> String.join("|", String.valueOf(s.id()), s.category(), s
                .name()
                .en(),
                s.name()
                        .pt(),
                s.name()
                        .it(),
                String.valueOf(s.minutes()), java.util.Arrays.stream(s.prices())
                        .mapToObj(String::valueOf)
                        .collect(java.util.stream.Collectors.joining(",")),
                s.color()));
    }

    @Test
    public void theVisitsAreTheTypeScriptSeeds() throws Exception {
        assertSame("visits", schedule.visits(), v -> String.join("|", String.valueOf(v.id()), String.valueOf(v
                .unitId()), String.valueOf(v.petId()), String.join(",",
                        v.serviceIds()
                                .stream()
                                .map(String::valueOf)
                                .toList()),
                String.valueOf(v.professionalId()), MINUTE.format(v.start()), MINUTE.format(v.end()), v.status(), v
                        .notes()
                        .en(),
                v.notes()
                        .pt(),
                v.notes()
                        .it(),
                String.join(";", v.events()
                        .stream()
                        .map(e -> String.join("~", MINUTE.format(e.at()), e.status(), String.valueOf(e.userId()), e
                                .note()
                                .en(),
                                e.note()
                                        .pt(),
                                e.note()
                                        .it()))
                        .toList())));
    }

    @Test
    public void theMedicalNotesAreTheTypeScriptSeeds() throws Exception {
        assertSame("notes", schedule.notes(), n -> String.join("|", String.valueOf(n.id()), String.valueOf(n.petId()),
                MINUTE.format(n.date()), String.valueOf(n.vetId()), n.html()
                        .en(),
                n.html()
                        .pt(),
                n.html()
                        .it()));
    }

    private static String texts(List<SeedData.Text> texts, Function<SeedData.Text, String> language) {
        return String.join(",", texts.stream()
                .map(language)
                .toList());
    }

    @Test
    public void theCategoriesAreTheTypeScriptSeeds() throws Exception {
        assertSame("categories", catalog.categories(),
                c -> String.join("|", String.valueOf(c.id()), c.parentId() == null
                        ? ""
                        : String.valueOf(c.parentId()),
                        c.name()
                                .en(),
                        c.name()
                                .pt(),
                        c.name()
                                .it(),
                        texts(c.attributes(), SeedData.Text::en), texts(c.attributes(), SeedData.Text::pt), texts(c
                                .attributes(), SeedData.Text::it),
                        String.join(",", c.relations()
                                .stream()
                                .map(r -> r.kind() + ":" + r.targetId())
                                .toList())));
    }

    @Test
    public void theSuppliersAreTheTypeScriptSeeds() throws Exception {
        assertSame("suppliers", catalog.suppliers(), s -> String.join("|", String.valueOf(s.id()), s.name(), s.cnpj(),
                String.valueOf(s.leadDays()), String.join(";", s.contacts()
                        .stream()
                        .map(c -> String.join("~", c.name(), c.phone(), c.email()))
                        .toList())));
    }

    @Test
    public void theProductsAreTheTypeScriptSeeds() throws Exception {
        assertSame("products", catalog.products(), p -> String.join("|", String.valueOf(p.id()), p.sku(), p.ean(), p
                .name()
                .en(),
                p.name()
                        .pt(),
                p.name()
                        .it(),
                p.line()
                        .en(),
                p.line()
                        .pt(),
                p.line()
                        .it(),
                String.valueOf(p.categoryId()), String.join(",", p.tags()), String.valueOf(p.price()), String.valueOf(p
                        .cost()),
                String.valueOf(p.supplierId()), String.valueOf(p.active())));
    }

    @Test
    public void theStockIsTheTypeScriptSeeds() throws Exception {
        assertSame("stock", catalog.stock(), l -> String.join("|", String.valueOf(l.productId()), String.valueOf(l
                .unitId()), String.valueOf(l.quantity()), String.valueOf(l.minimum()), l.batch(),
                l.expires() == null ? ""
                        : l.expires()
                                .toString()));
    }

    @Test
    public void thePurchaseOrdersAreTheTypeScriptSeeds() throws Exception {
        assertSame("orders", orders.orders(), o -> String.join("|", String.valueOf(o.id()), String.valueOf(o
                .supplierId()), String.valueOf(o.unitId()), o.status(), MINUTE.format(o.createdAt()), String.join(",",
                        o.items()
                                .stream()
                                .map(i -> i.productId() + ":" + i.quantity() + ":" + i.cost())
                                .toList())));
    }

    @Test
    public void theStockMovementsAreTheTypeScriptSeeds() throws Exception {
        assertSame("movements", orders.movements(), m -> String.join("|", String.valueOf(m.id()), String.valueOf(m
                .productId()), String.valueOf(m.unitId()), m.kind(), String.valueOf(m.quantity()), MINUTE.format(
                        m
                                .at()),
                String.valueOf(m.userId())));
    }

    @Test
    public void theSalesAreTheTypeScriptSeeds() throws Exception {
        assertSame("sales", sales.sales(), s -> String.join("|", String.valueOf(s.id()), String.valueOf(s.unitId()),
                String.valueOf(s.cashId()), String.valueOf(s.sellerId()), s.customerId() == null ? ""
                        : String.valueOf(s.customerId()),
                s.status(), MINUTE.format(s.at()), String.valueOf(s.total()), String.join(",", s.items()
                        .stream()
                        .map(i -> String.join(":", i.kind(), String.valueOf(i.refId()), String.valueOf(i.quantity()),
                                String.valueOf(i.price()), String.valueOf(i.discount())))
                        .toList()),
                String.join(",", s.payments()
                        .stream()
                        .map(p -> String.join(":", p.method(), String.valueOf(p.amount()), String.valueOf(p
                                .installments())))
                        .toList())));
    }

    @Test
    public void theCashRegistersAreTheTypeScriptSeeds() throws Exception {
        assertSame("cash", sales.cash(), c -> String.join("|", String.valueOf(c.id()), String.valueOf(c.unitId()), c
                .date()
                .toString(), String.valueOf(c.opening()), c.closing() == null ? "" : String.valueOf(c.closing()),
                c
                        .difference() == null ? "" : String.valueOf(c.difference()),
                String.join(";", c.movements()
                        .stream()
                        .map(m -> String.join("~", m.kind(), String.valueOf(m.amount()), MINUTE.format(m.at()), m
                                .note()
                                .en(),
                                m.note()
                                        .pt(),
                                m.note()
                                        .it()))
                        .toList())));
    }

    @Test
    public void theBalancesAfterTheSalesAreTheTypeScriptSeeds() throws Exception {
        assertSame("balances", List.copyOf(sales.balances()
                .entrySet()), b -> b.getKey() + "|" + b.getValue());
    }

    @Test
    public void theCampaignsAreTheTypeScriptSeeds() throws Exception {
        assertSame("campaigns", campaigns, c -> String.join("|", String.valueOf(c.id()), c.title()
                .en(),
                c.title()
                        .pt(),
                c.title()
                        .it(),
                c.html()
                        .en(),
                c.html()
                        .pt(),
                c.html()
                        .it(),
                String.valueOf(c.bannerId()), c.audienceFilter(), c.status(), String.join(",", c.recipientIds()
                        .stream()
                        .map(String::valueOf)
                        .toList())));
    }

    private static <T> void assertSame(String table, List<T> rows, Function<T, String> line) throws Exception {
        var expected = golden.getAsJsonObject(table);
        var lines = rows.stream()
                .map(line)
                .toList();
        var first = expected.getAsJsonArray("first");
        for (var i = 0; i < first.size(); i++) {
            assertEquals(table + " line " + (i + 1), first.get(i)
                    .getAsString(), lines.get(i));
        }
        assertEquals(table + ": count", expected.get("count")
                .getAsInt(), lines.size());
        var digest = HexFormat.of()
                .formatHex(MessageDigest.getInstance("SHA-256")
                        .digest(String.join("\n", lines)
                                .getBytes(StandardCharsets.UTF_8)));
        assertEquals(table + ": every line (sha-256)", expected.get("sha256")
                .getAsString(), digest);
    }

    private static String opt(Long value) {
        return value == null ? "" : value.toString();
    }
}
