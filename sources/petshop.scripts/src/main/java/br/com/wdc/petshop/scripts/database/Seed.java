package br.com.wdc.petshop.scripts.database;

import java.sql.Connection;
import java.util.Arrays;
import java.util.List;

import br.com.wdc.framework.api.security.PasswordVerifiers;
import br.com.wdc.framework.commons.log.Log;
import br.com.wdc.petshop.api.user.UserStructs;
import br.com.wdc.petshop.domain.security.Profile;
import br.com.wdc.petshop.domain.unit.Unit;
import br.com.wdc.petshop.domain.user.User;
import br.com.wdc.petshop.persistence.PetshopRepositoryBootstrap;

/**
 * The demonstration's data, the TypeScript pet shop's: the four units of the chain and its 24 staff members, each unit
 * with a manager, a receptionist, a cashier, a veterinarian and a groomer. Everyone signs in with the password
 * {@value UserStructs#DEMO_PASSWORD}. Written through the repositories, over the connection it is given ({@link #run}).
 *
 * <p>
 * So far the units and the staff, the customers and their pets, the schedule, the catalog with its stock, the purchase
 * orders with the stock movements, the sales with the cash registers, and the campaigns. The seed stores no file: the
 * campaigns' banners are drawn from the campaign.
 * </p>
 */
public final class Seed {

    private static final Log LOG = Log.getLogger(Seed.class);

    /** The units, ids 1 to 4. */
    static final List<Unit> UNITS = List.of(
            unit(1, "São Paulo", "São Paulo", "SP", -23.55, -46.63, 18_000_000),
            unit(2, "Campinas", "Campinas", "SP", -22.91, -47.06, 9_000_000),
            unit(3, "Curitiba", "Curitiba", "PR", -25.43, -49.27, 11_000_000),
            unit(4, "Belo Horizonte", "Belo Horizonte", "MG", -19.92, -43.94, 10_000_000));

    /** The staff, ids 1 to 24: the five of the sign-in screen first. */
    static final List<StaffMember> STAFF = List.of(
            new StaffMember("ana", "Ana Ribeiro", Profile.MANAGER, 1, 2, 3, 4),
            new StaffMember("bruno", "Bruno Carvalho", Profile.RECEPTIONIST, 1),
            new StaffMember("carla", "Carla Menezes", Profile.VETERINARIAN, 1, 2),
            new StaffMember("davi", "Davi Nogueira", Profile.GROOMER, 2),
            new StaffMember("elisa", "Elisa Prado", Profile.CASHIER, 3),
            new StaffMember("fernanda", "Fernanda Lima", Profile.MANAGER, 2, 3),
            new StaffMember("gustavo", "Gustavo Rocha", Profile.MANAGER, 4),
            new StaffMember("helena", "Helena Duarte", Profile.RECEPTIONIST, 2),
            new StaffMember("igor", "Igor Tavares", Profile.RECEPTIONIST, 3),
            new StaffMember("julia", "Júlia Farias", Profile.RECEPTIONIST, 4),
            new StaffMember("kleber", "Kléber Santana", Profile.CASHIER, 1),
            new StaffMember("laura", "Laura Bezerra", Profile.CASHIER, 2),
            new StaffMember("marcos", "Marcos Teixeira", Profile.CASHIER, 4),
            new StaffMember("natalia", "Natália Campos", Profile.VETERINARIAN, 1),
            new StaffMember("otavio", "Otávio Moura", Profile.VETERINARIAN, 2),
            new StaffMember("paula", "Paula Cavalcanti", Profile.VETERINARIAN, 3),
            new StaffMember("rafael", "Rafael Monteiro", Profile.VETERINARIAN, 4),
            new StaffMember("sandra", "Sandra Batista", Profile.GROOMER, 1),
            new StaffMember("tiago", "Tiago Correia", Profile.GROOMER, 1),
            new StaffMember("ursula", "Úrsula Pinto", Profile.GROOMER, 2),
            new StaffMember("vanessa", "Vanessa Araújo", Profile.GROOMER, 3),
            new StaffMember("wesley", "Wesley Ramos", Profile.GROOMER, 3),
            new StaffMember("yasmin", "Yasmin Freitas", Profile.GROOMER, 4),
            new StaffMember("zeca", "Zeca Machado", Profile.GROOMER, 4));

    /** A member of the staff as the seed knows them. */
    record StaffMember(String login, String name, Profile profile, long... unitIds) {

        @Override
        public boolean equals(Object other) {
            return other instanceof StaffMember that && this.login.equals(that.login);
        }

        @Override
        public int hashCode() {
            return this.login.hashCode();
        }

        @Override
        public String toString() {
            return this.login + " " + this.profile + " " + Arrays.toString(this.unitIds);
        }
    }

    private Seed() {
    }

    /** Writes the data over {@code connection}, which the caller commits; the sequences go on after the seed's keys. */
    public static void run(Connection connection) {
        // the seed's "today" is the server's: the day in the zone the database and the server run in
        run(connection, java.time.LocalDate.now(java.time.Clock.systemDefaultZone()));
    }

    /** The demonstration's data for {@code anchor}, the database's "today": the same anchor, the same data. */
    public static void run(Connection connection, java.time.LocalDate anchor) {
        var started = System.currentTimeMillis();
        var ctx = SeedContext.of(anchor);
        var counts = PetshopRepositoryBootstrap.overConnection(connection, repositories -> {
            UNITS.forEach(repositories.units()::insert);
            var id = 0L;
            for (var member : STAFF) {
                var units = Arrays.stream(member.unitIds())
                        .mapToObj(unitId -> new Unit().withId(unitId))
                        .toList();
                repositories.users()
                        .insert(new User()
                                .withId(++id)
                                .withLogin(member.login())
                                .withName(member.name())
                                .withPassword(PasswordVerifiers.fromPassword(UserStructs.DEMO_PASSWORD))
                                .withProfile(member.profile())
                                .withUnits(units));
            }
            var dsl = repositories.dsl();
            dsl.execute("SELECT setval('sq_unit', (SELECT max(id) FROM en_unit))");
            dsl.execute("SELECT setval('sq_user', (SELECT max(id) FROM en_user))");
            var taxonomy = SeedTaxonomy.load(dsl);
            var generated = SeedPeople.generate(ctx);
            var people = SeedPeople.load(dsl, generated);
            var generatedSchedule = SeedSchedule.generate(ctx, SeedSchedule.staff(), generated);
            var schedule = SeedSchedule.load(dsl, generatedSchedule);
            var generatedCatalog = SeedCatalog.generate(ctx);
            var catalog = SeedCatalog.load(dsl, generatedCatalog);
            var orders = SeedOrders.load(dsl, SeedOrders.generate(ctx, SeedSchedule.staff(), generatedCatalog));
            var generatedSales = SeedSales.generate(ctx, generatedSchedule.units(), SeedSchedule.staff(), generated
                    .customers(), generatedCatalog.products(), generatedSchedule.services(),
                    SeedCatalog.popularity(
                            ctx, generatedCatalog.products()));
            var sales = SeedSales.load(dsl, generatedSales, generated.customers());
            var campaigns = SeedCampaigns.load(dsl, SeedCampaigns.generate(ctx, generated, generatedSchedule
                    .visits(), generatedSales.sales(), generatedSales.balances()));
            var meta = br.com.wdc.petshop.persistence.scheme.Tables.EN_DEMO_META;
            dsl.insertInto(meta, meta.ID, meta.ANCHOR, meta.SEED_VERSION, meta.SEED_MS)
                    .values(1, anchor, SeedContext.SEED_VERSION, (int) (System.currentTimeMillis() - started))
                    .execute();
            return new int[] { taxonomy[0], taxonomy[1], people[0], people[1], people[2], schedule[0], schedule[1],
                    schedule[2], catalog[0], catalog[1], catalog[2], catalog[3], orders[0], orders[1], sales[0],
                    sales[1], campaigns };
        });
        LOG.info(
                "Seeded for {} in {} ms: {} units, {} users, {} species, {} breeds, {} customers, {} pets, {} vaccines, "
                        + "{} services, {} visits, {} medical notes, {} categories, {} suppliers, {} products, {} stock levels, "
                        + "{} purchase orders, {} stock movements, {} sales, {} cash registers, {} campaigns",
                anchor, System.currentTimeMillis() - started, UNITS.size(), STAFF.size(), counts[0], counts[1],
                counts[2],
                counts[3], counts[4], counts[5], counts[6], counts[7], counts[8], counts[9], counts[10], counts[11],
                counts[12], counts[13], counts[14], counts[15], counts[16]);
    }

    private static Unit unit(long id, String name, String city, String state, double latitude, double longitude,
            long monthlyGoal) {
        return new Unit()
                .withId(id)
                .withName(name)
                .withCity(city)
                .withState(state)
                .withLatitude(latitude)
                .withLongitude(longitude)
                .withMonthlyGoal(monthlyGoal);
    }
}
