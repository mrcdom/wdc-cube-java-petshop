package br.com.wdc.petshop.scripts.database;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import br.com.wdc.petshop.domain.customer.CepDirectory;
import br.com.wdc.petshop.scripts.database.SeedData.Text;

/**
 * The customers (2,400), their pets (3,600, with pedigree) and the dogs' and cats' vaccines: the TypeScript seed's
 * {@code customers.ts}, draw by draw in the same order, so the same anchor gives the same records.
 */
final class SeedPeople {

    static final int CUSTOMER_COUNT = 2400;

    static final int PET_COUNT = 3600;

    record Customer(long id, String name, String cpf, List<String> phones, String email, String cep, String address,
            Long referredBy, boolean marketing, int balance, LocalDateTime createdAt, long unitId) {
    }

    record Weight(LocalDate date, int grams) {
    }

    record Pet(long id, long customerId, String name, String speciesId, long breedId, String size, String sex,
            Text coat, LocalDate birth, boolean neutered, List<Weight> weights, Long fatherId, Long motherId,
            Text allergies) {
    }

    record Vaccine(long id, long petId, Text name, LocalDate date, String batch, LocalDate next) {
    }

    record People(List<Customer> customers, List<Pet> pets, List<Vaccine> vaccines) {
    }

    private static final List<Map.Entry<Long, Integer>> UNIT_SHARE = List.of(Map.entry(1L, 40), Map.entry(2L, 18),
            Map.entry(3L, 22), Map.entry(4L, 20));

    private static final List<Text> ALLERGIES = List.of(
            new Text("Chicken", "Frango", "Pollo"),
            new Text("Flea bites", "Picada de pulga", "Morso di pulce"),
            new Text("Scented shampoo", "Shampoo com perfume", "Shampoo profumato"),
            new Text("Metamizole", "Dipirona", "Metamizolo"),
            new Text("Food colouring", "Corantes", "Coloranti"),
            new Text("Grasses", "Gramíneas", "Graminacee"),
            new Text("Dust mites", "Ácaros", "Acari"),
            new Text("Penicillin", "Penicilina", "Penicillina"));

    private static final Map<String, int[]> AGE_DAYS = Map.of(
            "dog", new int[] { 70, 5000 },
            "cat", new int[] { 70, 5500 },
            "bird", new int[] { 120, 3000 },
            "rodent", new int[] { 60, 1300 },
            "reptile", new int[] { 200, 6000 },
            "fish", new int[] { 60, 900 });

    private static final Text RABIES = new Text("Rabies", "Antirrábica", "Antirabbica");

    private static final Map<String, List<Map.Entry<Text, Double>>> VACCINES = Map.of(
            "dog", List.of(
                    Map.entry(new Text("Canine distemper (V10)", "V10 (polivalente)", "Cimurro e polivalente (V10)"),
                            0.85),
                    Map.entry(RABIES, 0.8),
                    Map.entry(new Text("Kennel cough", "Gripe canina", "Tosse dei canili"), 0.4),
                    Map.entry(new Text("Giardia", "Giárdia", "Giardia"), 0.25)),
            "cat", List.of(
                    Map.entry(new Text("Feline panleukopenia (FVRCP)", "V5 (polivalente felina)",
                            "Trivalente felina (V5)"), 0.8),
                    Map.entry(RABIES, 0.7),
                    Map.entry(new Text("FeLV", "FeLV", "FeLV"), 0.35)));

    private SeedPeople() {
    }

    static People generate(SeedContext ctx) {
        var taxonomy = SeedTaxonomy.Taxonomy.get();
        var customers = customers(ctx);
        var pets = pets(ctx, customers, taxonomy);
        return new People(customers, pets, vaccines(ctx, pets));
    }

    // :: Customers

    private static String phone(SeedRng rng, String ddd, boolean mobile) {
        return mobile ? ddd + "9" + rng.integer(6, 9) + rng.digits(7) : ddd + "3" + rng.digits(7);
    }

    private static String slug(String text) {
        return SeedText.normalize(text)
                .replaceAll("[^a-z]", "");
    }

    static List<Customer> customers(SeedContext ctx) {
        var names = SeedNames.get();
        var rng = ctx.rng("tutores");
        var cpfs = new HashSet<String>();
        var customers = new ArrayList<Customer>(CUSTOMER_COUNT);
        var byUnit = new HashMap<Long, List<Long>>();
        for (long id = 1; id <= CUSTOMER_COUNT; id++) {
            var female = rng.chance(0.58);
            var first = rng.pick(female ? names.firstNamesF : names.firstNamesM);
            var last = rng.pick(names.lastNames);
            var middle = rng.chance(0.45) ? " " + rng.pick(names.lastNames) : "";
            long unitId = rng.weighted(UNIT_SHARE);
            var range = CepDirectory.rangeOf(unitId);
            var cpf = SeedText.randomCpf(rng);
            while (cpfs.contains(cpf)) {
                cpf = SeedText.randomCpf(rng);
            }
            cpfs.add(cpf);
            var cep = pad(rng.integer(range.from(), range.to()), 5) + rng.digits(3);
            var info = CepDirectory.find(cep);
            var phones = new ArrayList<String>();
            phones.add(phone(rng, range.ddd(), true));
            if (rng.chance(0.3)) {
                phones.add(phone(rng, range.ddd(), rng.chance(0.4)));
            }
            var peers = byUnit.computeIfAbsent(unitId, _ -> new ArrayList<>());
            var email = slug(first) + "." + slug(last) + id + "@petmail.example";
            var number = rng.integer(10, 3999);
            var flat = rng.chance(0.3) ? ", apto " + rng.integer(11, 184) : "";
            var address = info.street() + ", " + number + flat + " — " + info.district();
            Long referredBy = peers.size() > 20 && rng.chance(0.12) ? rng.pick(peers) : null;
            var marketing = rng.chance(0.62);
            // created in order: the highest id is the most recent
            var daysBack = Math.round(1100 * StrictMath.pow(1 - (double) id / CUSTOMER_COUNT, 1.3)) + rng.integer(0, 3);
            var hour = rng.integer(8, 17);
            var minute = rng.integer(0, 59);
            var createdAt = ctx.anchor()
                    .minusDays(daysBack)
                    .atTime(LocalTime.of(hour, minute));
            customers.add(new Customer(id, first + middle + " " + last, cpf, List.copyOf(phones), email, cep, address,
                    referredBy, marketing, 0, createdAt, unitId));
            peers.add(id);
        }
        return customers;
    }

    // :: Pets

    /** The typical weight in grams by species and size. */
    private static double typicalWeight(String speciesId, String size, SeedTaxonomy.Breed breed) {
        return switch (speciesId) {
        case "dog" -> switch (size) {
        case "S" -> 5500;
        case "M" -> 14000;
        case "L" -> 30000;
        default -> 52000;
        };
        case "cat" -> "M".equals(size) ? 6500 : 4300;
        case "bird" -> birdWeight(breed);
        case "rodent" -> rodentWeight(breed);
        case "reptile" -> "M".equals(size) ? 4000 : 700;
        default -> 15;
        };
    }

    private record Draft(int order, long customerId, String name, String speciesId, SeedTaxonomy.Breed breed,
            String sex, Text coat, LocalDate birth, boolean neutered, List<Weight> weights, Text allergies) {
    }

    static List<Pet> pets(SeedContext ctx, List<Customer> customers, SeedTaxonomy.Taxonomy taxonomy) {
        var names = SeedNames.get();
        var rng = ctx.rng("pets");
        var owners = new ArrayList<Long>(PET_COUNT);
        customers.forEach(customer -> owners.add(customer.id()));
        for (var i = customers.size(); i < PET_COUNT; i++) {
            owners.add(rng.pick(customers)
                    .id());
        }
        var shares = taxonomy.species()
                .stream()
                .map(species -> Map.entry(species.id(), species.share()))
                .toList();
        var breedsOf = new LinkedHashMap<String, List<SeedTaxonomy.Breed>>();
        for (var breed : taxonomy.breeds()) {
            breedsOf.computeIfAbsent(breed.speciesId(), _ -> new ArrayList<>())
                    .add(breed);
        }
        var srdGroup = taxonomy.srdGroup();

        var drafts = new ArrayList<Draft>(PET_COUNT);
        for (var order = 0; order < owners.size(); order++) {
            var speciesId = rng.weighted(shares);
            var species = taxonomy.species(speciesId);
            var breeds = breedsOf.get(speciesId);
            // mixed breed (SRD) is common among dogs and cats
            var srd = ("dog".equals(speciesId) || "cat".equals(speciesId))
                    && rng.chance("dog".equals(speciesId) ? 0.28 : 0.55);
            var breed = rng.pick(breeds.stream()
                    .filter(candidate -> candidate.group()
                            .equals(srdGroup) == srd)
                    .toList());
            var sex = rng.chance(0.5) ? "M" : "F";
            var ages = AGE_DAYS.get(speciesId);
            var ageDays = Math.round(ages[0] + (ages[1] - ages[0]) * StrictMath.pow(rng.next(), 1.6));
            var birth = ctx.anchor()
                    .minusDays(ageDays);
            var size = breed.size();
            var adult = typicalWeight(speciesId, size, breed) * (0.8 + rng.next() * 0.4);
            var weights = weights(ctx, rng, speciesId, size, adult, ageDays);
            var name = rng.pick("M".equals(sex) ? names.petNamesM : names.petNamesF);
            var coat = rng.pick(species.coats());
            var neutered = rng.chance(neuteredShare(speciesId));
            List<Text> drawn = rng.chance(0.08) ? rng.sample(ALLERGIES, rng.integer(1, 2)) : List.of();
            drafts.add(new Draft(order, owners.get(order), name, speciesId, breed, sex, coat, birth, neutered,
                    List.copyOf(weights), joined(drawn)));
        }
        drafts.sort(Comparator.comparing(Draft::birth)
                .thenComparingInt(Draft::order));

        // pedigree: purebred parents of the same stock (already made), at least a year older
        var byBreed = new HashMap<Long, List<Pet>>();
        var pets = new ArrayList<Pet>(PET_COUNT);
        for (var index = 0; index < drafts.size(); index++) {
            var draft = drafts.get(index);
            var breedId = draft.breed()
                    .id();
            var pool = byBreed.computeIfAbsent(breedId, _ -> new ArrayList<>());
            var parents = parentsOf(draft, pool, srdGroup, rng);
            var pet = new Pet(index + 1L, draft.customerId(), draft.name(), draft.speciesId(), breedId, draft.breed()
                    .size(), draft.sex(), draft.coat(), draft.birth(), draft.neutered(), draft.weights(),
                    parents
                            .fatherId(),
                    parents.motherId(), draft.allergies());
            pool.add(pet);
            pets.add(pet);
        }
        return pets;
    }

    /**
     * A pet's weighings: up to five, back from the anchor day, growing to its adult weight; none before a month old.
     */
    private static List<Weight> weights(SeedContext ctx, SeedRng rng, String speciesId, String size, double adult,
            long ageDays) {
        var weights = new ArrayList<Weight>();
        var count = rng.integer(1, 5);
        var big = "dog".equals(speciesId) && ("L".equals(size) || "XL".equals(size));
        for (var i = count - 1; i >= 0; i--) {
            var back = i * rng.integer(30, 75) + rng.integer(0, 20);
            if (back <= ageDays - 30) {
                var growth = Math.min(1, 0.25 + (ageDays - back) / (big ? 540.0 : 365.0));
                var grams = Math.max(5, Math.round(adult * growth * (0.97 + rng.next() * 0.06) / 10) * 10);
                weights.add(new Weight(ctx.anchor()
                        .minusDays(back), (int) grams));
            }
        }
        return weights;
    }

    private record Parents(Long fatherId, Long motherId) {
    }

    /**
     * A purebred dog's or cat's parents, now and then: of the same stock (already made), at least a year older and not
     * eight more; none when there is no such father or mother.
     */
    private static Parents parentsOf(Draft draft, List<Pet> pool, Text srdGroup, SeedRng rng) {
        if (!("dog".equals(draft.speciesId()) || "cat".equals(draft.speciesId())) || draft.breed()
                .group()
                .equals(srdGroup) || !rng.chance(0.35)) {
            return new Parents(null, null);
        }
        var limit = draft.birth()
                .minusDays(365);
        var older = pool.stream()
                .filter(p -> !p.birth()
                        .isAfter(limit)
                        && !p.birth()
                                .isBefore(limit.minusDays(3000)))
                .toList();
        var fathers = older.stream()
                .filter(p -> "M".equals(p.sex()))
                .toList();
        var mothers = older.stream()
                .filter(p -> "F".equals(p.sex()))
                .toList();
        var fatherId = fathers.isEmpty() ? null
                : rng.pick(fathers)
                        .id();
        var motherId = mothers.isEmpty() ? null
                : rng.pick(mothers)
                        .id();
        return new Parents(fatherId, motherId);
    }

    /** The allergies drawn, as one text per language. */
    private static Text joined(List<Text> list) {
        return new Text(String.join(", ", list.stream()
                .map(Text::en)
                .toList()),
                String.join(", ", list.stream()
                        .map(Text::pt)
                        .toList()),
                String.join(", ", list.stream()
                        .map(Text::it)
                        .toList()));
    }

    // :: Vaccines

    static List<Vaccine> vaccines(SeedContext ctx, List<Pet> pets) {
        var rng = ctx.rng("vacinas");
        var vaccines = new ArrayList<Vaccine>();
        for (var pet : pets) {
            vaccinate(pet, ctx, rng, vaccines);
        }
        return vaccines;
    }

    // :: Loading

    /** Loads the customers, their phones, the pets, their weighings and the vaccines; answers their counts. */
    static int[] load(org.jooq.DSLContext dsl, People people) {
        var c = br.com.wdc.petshop.persistence.scheme.Tables.EN_CUSTOMER;
        var ph = br.com.wdc.petshop.persistence.scheme.Tables.EN_CUSTOMER_PHONE;
        var p = br.com.wdc.petshop.persistence.scheme.Tables.EN_PET;
        var w = br.com.wdc.petshop.persistence.scheme.Tables.EN_PET_WEIGHT;
        var v = br.com.wdc.petshop.persistence.scheme.Tables.EN_VACCINE;
        SeedLoad.rows(dsl, c, List.of(c.ID, c.NAME, c.CPF, c.EMAIL, c.CEP, c.ADDRESS, c.REFERRED_BY, c.MARKETING,
                c.BALANCE, c.CREATED_AT, c.UNIT_ID), people.customers(),
                row -> java.util.Arrays.asList(row.id(),
                        row.name(), row.cpf(), row.email(), row.cep(), row.address(), row.referredBy(), row.marketing(),
                        row.balance(), row.createdAt(), row.unitId()));
        var phones = new ArrayList<Object[]>();
        for (var customer : people.customers()) {
            for (var i = 0; i < customer.phones()
                    .size(); i++) {
                phones.add(new Object[] { customer.id(), i + 1, customer.phones()
                        .get(i) });
            }
        }
        SeedLoad.rows(dsl, ph, List.of(ph.CUSTOMER_ID, ph.POSITION, ph.PHONE), phones, java.util.Arrays::asList);
        SeedLoad.rows(dsl, p, List.of(p.ID, p.CUSTOMER_ID, p.NAME, p.SPECIES_ID, p.BREED_ID, p.SIZE, p.SEX, p.COAT,
                p.COAT_PT, p.COAT_IT, p.BIRTH, p.NEUTERED, p.FATHER_ID, p.MOTHER_ID, p.ALLERGIES, p.ALLERGIES_PT,
                p.ALLERGIES_IT), people.pets(),
                row -> java.util.Arrays.asList(row.id(), row.customerId(), row.name(),
                        row.speciesId(), row.breedId(), row.size(), row.sex(), row.coat()
                                .en(),
                        row.coat()
                                .pt(),
                        row.coat()
                                .it(),
                        row.birth(), row.neutered(), row.fatherId(), row.motherId(), row.allergies()
                                .en(),
                        row.allergies()
                                .pt(),
                        row.allergies()
                                .it()));
        var weights = new ArrayList<Object[]>();
        for (var pet : people.pets()) {
            for (var i = 0; i < pet.weights()
                    .size(); i++) {
                var weight = pet.weights()
                        .get(i);
                weights.add(new Object[] { pet.id(), i + 1, weight.date(), weight.grams() });
            }
        }
        SeedLoad.rows(dsl, w, List.of(w.PET_ID, w.POSITION, w.WEIGHED_ON, w.GRAMS), weights, java.util.Arrays::asList);
        SeedLoad.rows(dsl, v, List.of(v.ID, v.PET_ID, v.NAME, v.NAME_PT, v.NAME_IT, v.APPLIED_ON, v.BATCH, v.NEXT_DOSE),
                people.vaccines(), row -> java.util.Arrays.asList(row.id(), row.petId(), row.name()
                        .en(),
                        row.name()
                                .pt(),
                        row.name()
                                .it(),
                        row.date(), row.batch(), row.next()));
        SeedLoad.sequenceAfter(dsl, "sq_customer", "en_customer");
        SeedLoad.sequenceAfter(dsl, "sq_pet", "en_pet");
        SeedLoad.sequenceAfter(dsl, "sq_vaccine", "en_vaccine");
        return new int[] { people.customers()
                .size(),
                people.pets()
                        .size(),
                people.vaccines()
                        .size() };
    }

    private static LocalDate max(LocalDate a, LocalDate b) {
        return a.isAfter(b) ? a : b;
    }

    private static String pad(int value, int width) {
        var text = String.valueOf(value);
        return text.length() >= width ? text : "0".repeat(width - text.length()) + text;
    }

    private static double birdWeight(SeedTaxonomy.Breed breed) {
        if ("Cacatua".equals(breed.name()
                .pt())) {
            return 600;
        }
        return "Outras".equals(breed.group()
                .pt()) ? 400 : 90;
    }

    private static double rodentWeight(SeedTaxonomy.Breed breed) {
        if ("Lagomorfos".equals(breed.group()
                .pt())) {
            return 2000;
        }
        return switch (Objects.requireNonNullElse(breed.name()
                .pt(), "")) {
        case "Chinchila" -> 600;
        case "Furão" -> 1200;
        default -> 150;
        };
    }

    /** The share of the species' pets that are neutered. */
    private static double neuteredShare(String speciesId) {
        return switch (speciesId) {
        case "dog" -> 0.55;
        case "cat" -> 0.75;
        default -> 0.05;
        };
    }

    /** The doses a pet took in the last year, from two months old on, in {@code vaccines}. */
    private static void vaccinate(Pet pet, SeedContext ctx, SeedRng rng, List<Vaccine> vaccines) {
        var list = VACCINES.get(pet.speciesId());
        if (list == null) {
            return;
        }
        var earliest = max(ctx.anchor()
                .minusDays(360),
                pet.birth()
                        .plusDays(60));
        if (!earliest.isBefore(ctx.anchor())) {
            return;
        }
        var span = (int) ChronoUnit.DAYS.between(earliest, ctx.anchor());
        for (var entry : list) {
            if (rng.chance(entry.getValue())) {
                var date = earliest.plusDays(rng.integer(0, span));
                vaccines.add(new Vaccine(vaccines.size() + 1L, pet.id(), entry.getKey(), date, "L" + rng.digits(6),
                        date.plusDays(365)));
            }
        }
    }
}
