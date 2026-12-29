package br.com.wdc.petshop.scripts.database;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

import br.com.wdc.petshop.domain.security.Profile;
import br.com.wdc.petshop.scripts.database.SeedData.Text;

/**
 * The units' opening hours and holidays, the 40 services and the schedule (about 25 thousand visits, six months back
 * and one ahead), with each visit's timeline and the medical notes of the consultations done: the TypeScript seed's
 * {@code units.ts} and {@code schedule.ts}, draw by draw in the same order.
 */
final class SeedSchedule {

    /** A unit as the schedule reads it: the hours by weekday (0 = Sunday; none: closed) and the holidays. */
    record Unit(long id, Map<Integer, LocalTime[]> hours, List<LocalDate> holidays) {
    }

    record Service(long id, String category, Text name, int minutes, int[] prices, String color) {
    }

    record Event(LocalDateTime at, String status, long userId, Text note) {
    }

    record Visit(long id, long unitId, long petId, List<Long> serviceIds, long professionalId, LocalDateTime start,
            LocalDateTime end, String status, Text notes, List<Event> events) {
    }

    record Note(long id, long petId, LocalDateTime date, long vetId, Text html) {
    }

    record Schedule(List<Unit> units, List<Service> services, List<Visit> visits, List<Note> notes) {
    }

    /** A member of the staff as the schedule reads them (the seed's {@code USERS}). */
    record Staff(long id, Profile profile, List<Long> unitIds) {
    }

    /** The seed's staff, ids 1 to 24 in its order, as the schedule reads them. */
    static List<Staff> staff() {
        var staff = new ArrayList<Staff>();
        var id = 0L;
        for (var member : Seed.STAFF) {
            staff.add(new Staff(++id, member.profile(), java.util.Arrays.stream(member.unitIds())
                    .boxed()
                    .toList()));
        }
        return List.copyOf(staff);
    }

    // :: Units

    /** Every unit's week: closed on Sundays, 08:00 to 18:00, Saturdays to 14:00. */
    static final Map<Integer, LocalTime[]> WEEK = week();

    /** Each unit's municipal holiday (month and day). */
    private static final Map<Long, List<String>> LOCAL_HOLIDAYS = Map.of(1L, List.of("01-25"), 2L, List.of("07-14"), 3L,
            List.of("09-08"), 4L, List.of("12-08"));

    private static Map<Integer, LocalTime[]> week() {
        var week = new LinkedHashMap<Integer, LocalTime[]>();
        for (var day = 1; day <= 5; day++) {
            week.put(day, new LocalTime[] { LocalTime.of(8, 0), LocalTime.of(18, 0) });
        }
        week.put(6, new LocalTime[] { LocalTime.of(8, 0), LocalTime.of(14, 0) });
        return week;
    }

    /** The units, with the holidays of the year before the anchor's to the year after. */
    static List<Unit> units(LocalDate anchor) {
        var units = new ArrayList<Unit>();
        for (long id = 1; id <= 4; id++) {
            var holidays = new TreeSet<LocalDate>();
            for (var year = anchor.getYear() - 1; year <= anchor.getYear() + 1; year++) {
                holidays.addAll(nationalHolidays(year));
                for (var monthDay : LOCAL_HOLIDAYS.get(id)) {
                    holidays.add(LocalDate.parse(year + "-" + monthDay));
                }
            }
            units.add(new Unit(id, WEEK, List.copyOf(holidays)));
        }
        return units;
    }

    /** Easter Sunday (Meeus/Jones/Butcher). */
    static LocalDate easter(int year) {
        var a = year % 19;
        var b = Math.floorDiv(year, 100);
        var c = year % 100;
        var d = Math.floorDiv(b, 4);
        var e = b % 4;
        var f = Math.floorDiv(b + 8, 25);
        var g = Math.floorDiv(b - f + 1, 3);
        var h = (19 * a + b - d - g + 15) % 30;
        var i = Math.floorDiv(c, 4);
        var k = c % 4;
        var l = (32 + 2 * e + 2 * i - h - k) % 7;
        var m = Math.floorDiv(a + 11 * h + 22 * l, 451);
        var month = Math.floorDiv(h + l - 7 * m + 114, 31);
        var day = ((h + l - 7 * m + 114) % 31) + 1;
        return LocalDate.of(year, month, day);
    }

    /** The national holidays of the year: the fixed ones, and those that move with Easter. */
    static List<LocalDate> nationalHolidays(int year) {
        var holidays = new TreeSet<LocalDate>();
        for (var monthDay : List.of("01-01", "04-21", "05-01", "09-07", "10-12", "11-02", "11-15", "11-20", "12-25")) {
            holidays.add(LocalDate.parse(year + "-" + monthDay));
        }
        var e = easter(year);
        holidays.add(e.minusDays(48));
        holidays.add(e.minusDays(47));
        holidays.add(e.minusDays(2));
        holidays.add(e.plusDays(60));
        return List.copyOf(holidays);
    }

    /** A day's hours: when the unit opens and closes, in minutes from midnight. */
    record OpenHours(int opens, int closes) {
    }

    /** The unit's opening hours on {@code date}; {@code null} when closed (a holiday, or its weekday). */
    static OpenHours openHours(Unit unit, LocalDate date) {
        if (unit.holidays()
                .contains(date)) {
            return null;
        }
        var hours = unit.hours()
                .get(weekday(date));
        return hours == null ? null : new OpenHours(hours[0].toSecondOfDay() / 60, hours[1].toSecondOfDay() / 60);
    }

    /** 0 is Sunday. */
    static int weekday(LocalDate date) {
        return date.getDayOfWeek() == DayOfWeek.SUNDAY ? 0
                : date.getDayOfWeek()
                        .getValue();
    }

    // :: Services

    private record ServiceDef(String category, Text name, int minutes, int priceS, double factor) {
    }

    private static final List<ServiceDef> SERVICE_DEFS = List.of(
            new ServiceDef("bath", new Text("Standard bath", "Banho tradicional", "Bagno tradizionale"), 60, 4500,
                    1.35),
            new ServiceDef("bath", new Text("Short-coat bath", "Banho pelo curto", "Bagno pelo corto"), 45, 4000, 1.3),
            new ServiceDef("bath", new Text("Long-coat bath", "Banho pelo longo", "Bagno pelo lungo"), 75, 5500, 1.4),
            new ServiceDef("bath", new Text("Medicated bath", "Banho medicamentoso", "Bagno medicato"), 60, 6500, 1.35),
            new ServiceDef("bath", new Text("Flea bath", "Banho antipulgas", "Bagno antipulci"), 60, 6000, 1.35),
            new ServiceDef("bath", new Text("Soaking tub bath", "Banho de ofurô", "Bagno in vasca ofurô"), 75, 8000,
                    1.3),
            new ServiceDef("bath", new Text("Dry bath (cats)", "Banho a seco (gatos)", "Bagno a secco (gatti)"), 45,
                    5500, 1.2),
            new ServiceDef("bath", new Text("Hypoallergenic bath", "Banho hipoalergênico", "Bagno ipoallergenico"), 60,
                    6000, 1.35),
            new ServiceDef("grooming", new Text("Sanitary trim", "Tosa higiênica", "Tosatura igienica"), 30, 3500, 1.3),
            new ServiceDef("grooming", new Text("Clipper cut", "Tosa na máquina", "Tosatura a macchinetta"), 60, 6000,
                    1.4),
            new ServiceDef("grooming", new Text("Scissor cut", "Tosa na tesoura", "Tosatura a forbice"), 90, 8500, 1.4),
            new ServiceDef("grooming", new Text("Breed-standard cut", "Tosa da raça", "Toelettatura di razza"), 90,
                    9500, 1.45),
            new ServiceDef("grooming", new Text("Puppy cut", "Tosa bebê", "Taglio cucciolo"), 60, 6500, 1.35),
            new ServiceDef("grooming", new Text("Summer cut", "Tosa de verão", "Tosatura estiva"), 60, 6000, 1.4),
            new ServiceDef("grooming", new Text("Dematting", "Desembolo", "Rimozione nodi"), 45, 5000, 1.4),
            new ServiceDef("grooming", new Text("Lion cut (cats)", "Tosa de gatos (leão)", "Taglio leone (gatti)"), 60,
                    9000, 1.2),
            new ServiceDef("bath_grooming",
                    new Text("Bath and sanitary trim", "Banho e tosa higiênica", "Bagno e tosatura igienica"), 90, 7000,
                    1.35),
            new ServiceDef("bath_grooming",
                    new Text("Bath and clipper cut", "Banho e tosa na máquina", "Bagno e tosatura a macchinetta"), 105,
                    9500, 1.4),
            new ServiceDef("bath_grooming",
                    new Text("Bath and scissor cut", "Banho e tosa na tesoura", "Bagno e tosatura a forbice"), 120,
                    12000, 1.4),
            new ServiceDef("bath_grooming",
                    new Text("Bath and breed-standard cut", "Banho e tosa da raça", "Bagno e toelettatura di razza"),
                    120, 13500, 1.45),
            new ServiceDef("bath_grooming",
                    new Text("Monthly package (4 baths)", "Pacote mensal (4 banhos)", "Pacchetto mensile (4 bagni)"),
                    60, 16000, 1.35),
            new ServiceDef("bath_grooming", new Text("Full spa", "Spa completo", "Spa completa"), 150, 18000, 1.35),
            new ServiceDef("beauty_care", new Text("Nail trim", "Corte de unhas", "Taglio unghie"), 15, 2000, 1.2),
            new ServiceDef("beauty_care", new Text("Teeth brushing", "Escovação dental", "Pulizia dei denti"), 20, 2500,
                    1.2),
            new ServiceDef("beauty_care",
                    new Text("Coat conditioning", "Hidratação de pelos", "Trattamento idratante del pelo"), 30, 4000,
                    1.3),
            new ServiceDef("consultation", new Text("Wellness exam", "Consulta clínica", "Visita clinica"), 30, 15000,
                    1),
            new ServiceDef("consultation", new Text("Follow-up visit", "Retorno", "Controllo"), 20, 0, 1),
            new ServiceDef("consultation", new Text("Emergency visit", "Consulta de emergência", "Visita d'urgenza"),
                    40, 25000, 1),
            new ServiceDef("consultation",
                    new Text("Dermatology consultation", "Consulta dermatológica", "Visita dermatologica"), 40, 22000,
                    1),
            new ServiceDef("consultation", new Text("Annual checkup", "Check-up anual", "Check-up annuale"), 40, 28000,
                    1.1),
            new ServiceDef("consultation",
                    new Text("Exotic animal consultation", "Consulta de animais silvestres", "Visita animali esotici"),
                    40, 24000, 1),
            new ServiceDef("vaccination", new Text("DHPP+L vaccine (V10)", "Vacina V10", "Vaccino V10"), 15, 12000, 1),
            new ServiceDef("vaccination", new Text("Rabies vaccine", "Vacina antirrábica", "Vaccino antirabbico"), 15,
                    8000, 1),
            new ServiceDef("vaccination",
                    new Text("Feline FVRCP vaccine (V5)", "Vacina V5 felina", "Vaccino felino V5"), 15, 14000, 1),
            new ServiceDef("vaccination",
                    new Text("Canine flu vaccine", "Vacina gripe canina", "Vaccino influenza canina"), 15, 11000, 1),
            new ServiceDef("vaccination", new Text("Giardia vaccine", "Vacina giárdia", "Vaccino giardia"), 15, 10000,
                    1),
            new ServiceDef("vaccination", new Text("FeLV vaccine", "Vacina FeLV", "Vaccino FeLV"), 15, 15000, 1),
            new ServiceDef("boarding", new Text("Daycare (day)", "Creche (diária)", "Asilo diurno (giornata)"), 600,
                    7000, 1.25),
            new ServiceDef("boarding", new Text("Hotel (overnight)", "Hotel (pernoite)", "Hotel (pernottamento)"), 600,
                    11000, 1.25),
            new ServiceDef("boarding",
                    new Text("Day pass with playtime", "Day use com recreação", "Day use con attività ricreative"), 360,
                    5500, 1.25));

    /** The service categories' colors on the schedule (the domain's {@code SERVICE_CATEGORIES}). */
    static final Map<String, String> CATEGORY_COLORS = Map.of("bath", "#4f9bd9", "grooming", "#8c6bc8",
            "bath_grooming", "#3bb3a0", "beauty_care", "#e07bb0", "consultation", "#e0803a", "vaccination", "#d9534f",
            "boarding", "#8aa83b");

    /** The services, ids 1 to 40: each size's price the small one's times the factor, to the real. */
    static List<Service> services() {
        var services = new ArrayList<Service>();
        for (var index = 0; index < SERVICE_DEFS.size(); index++) {
            var def = SERVICE_DEFS.get(index);
            var prices = new int[4];
            for (var i = 0; i < 4; i++) {
                prices[i] = (int) (Math.round(def.priceS() * StrictMath.pow(def.factor(), i) / 100) * 100);
            }
            services.add(new Service(index + 1L, def.category(), def.name(), def.minutes(), prices,
                    CATEGORY_COLORS.get(def.category())));
        }
        return services;
    }

    // :: Visits

    private static final Text EMPTY = new Text("", "", "");

    private static final List<Text> NOTES = List.of(
            new Text("Owner asked us to be careful with the ears.", "Tutor pediu cuidado com as orelhas.",
                    "Il proprietario chiede attenzione alle orecchie."),
            new Text("Pet gets nervous with the dryer.", "Pet agitado com secador.", "Animale agitato con il phon."),
            new Text("Use hypoallergenic shampoo.", "Usar shampoo hipoalergênico.", "Usare shampoo ipoallergenico."),
            new Text("First visit.", "Primeira visita.", "Prima visita."),
            new Text("Bring vaccination record.", "Trazer carteira de vacinação.",
                    "Portare il libretto delle vaccinazioni."),
            new Text("Pick-up and drop-off (pet taxi).", "Levar e buscar (táxi dog).",
                    "Ritiro e consegna (taxi per animali)."),
            EMPTY, EMPTY, EMPTY, EMPTY, EMPTY, EMPTY);

    private static final Text CANCELLED_BY_OWNER = new Text("Cancelled by the owner.", "Cancelado pelo tutor.",
            "Annullato dal proprietario.");

    private static final List<String> FLOW = List.of("confirmed", "in_progress", "ready", "picked_up");

    /** What a veterinarian's visit is, and a groomer's, by weight. */
    private static final List<Map.Entry<String, Integer>> VET_CATEGORIES = List.of(Map.entry("consultation", 70), Map
            .entry("vaccination", 30));

    private static final List<Map.Entry<String, Integer>> GROOM_CATEGORIES = List.of(Map.entry("bath", 40), Map.entry(
            "bath_grooming", 30), Map.entry("grooming", 15), Map.entry("beauty_care", 15));

    /** The schedule's generation (the seed's {@code generateVisits}). */
    private static final class Generation {

        final SeedRng rng;

        final List<Staff> users;

        final long nowAbs;

        final List<Visit> visits = new ArrayList<>();

        final List<Note> notes = new ArrayList<>();

        /** The services by category. */
        final Map<String, List<Service>> byCategory = new LinkedHashMap<>();

        /** The pets of each unit (their customer's) that bath and grooming take: only dogs and cats. */
        final Map<Long, List<SeedPeople.Pet>> groomPets = new LinkedHashMap<>();

        /** The pets of each unit, every one a veterinarian takes. */
        final Map<Long, List<SeedPeople.Pet>> anyPets = new LinkedHashMap<>();

        Generation(SeedContext ctx, List<Staff> users, List<Unit> units, List<Service> services,
                SeedPeople.People people) {
            this.rng = ctx.rng("agenda");
            this.users = users;
            this.nowAbs = absMinutes(ctx.now());
            for (var service : services) {
                this.byCategory.computeIfAbsent(service.category(), _ -> new ArrayList<>())
                        .add(service);
            }
            var unitOfCustomer = new LinkedHashMap<Long, Long>();
            people.customers()
                    .forEach(customer -> unitOfCustomer.put(customer.id(), customer.unitId()));
            for (var unit : units) {
                this.groomPets.put(unit.id(), new ArrayList<>());
                this.anyPets.put(unit.id(), new ArrayList<>());
            }
            for (var pet : people.pets()) {
                var unitId = unitOfCustomer.get(pet.customerId());
                this.anyPets.get(unitId)
                        .add(pet);
                if ("dog".equals(pet.speciesId()) || "cat".equals(pet.speciesId())) {
                    this.groomPets.get(unitId)
                            .add(pet);
                }
            }
        }

        /** A day at every unit open: each professional's visits, then the boarders. */
        void day(List<Unit> units, long day, long anchorDay) {
            var date = LocalDate.ofEpochDay(day);
            var distance = day - anchorDay;
            // the past is full; the future thins out with the distance
            var fill = distance <= 0 ? 0.93 : Math.max(0.2, 0.85 - distance * 0.02);
            for (var unit : units) {
                var hours = openHours(unit, date);
                if (hours != null) {
                    for (var user : this.users) {
                        // a veterinarian or a groomer, at this unit that day
                        if (serves(user) && user.unitIds()
                                .contains(unit.id()) && workUnitOf(user, date) == unit.id()) {
                            workday(unit, user, hours, day * 1440, fill);
                        }
                    }
                    boarders(unit, hours, day * 1440, distance);
                }
            }
        }

        /** A professional's visits through the day, one after the other, some of the times left free. */
        private void workday(Unit unit, Staff user, OpenHours hours, long base, double fill) {
            var close = hours.closes();
            var vet = user.profile() == Profile.VETERINARIAN;
            var t = hours.opens() + this.rng.pick(List.of(0, 0, 15, 30));
            while (t < close) {
                var category = this.rng.weighted(vet ? VET_CATEGORIES : GROOM_CATEGORIES);
                var main = this.rng.pick(this.byCategory.get(category));
                var chosen = new ArrayList<Service>();
                chosen.add(main);
                if (!vet && !"beauty_care".equals(category) && this.rng.chance(0.25)) {
                    chosen.add(this.rng.pick(this.byCategory.get("beauty_care")));
                }
                var minutes = chosen.stream()
                        .mapToInt(Service::minutes)
                        .sum();
                if (t + minutes > close) {
                    return;
                }
                if (this.rng.chance(fill)) {
                    var pet = this.rng.pick(vet ? this.anyPets.get(unit.id()) : this.groomPets.get(unit.id()));
                    push(unit, pet, List.copyOf(chosen), user, base + t, base + t + minutes);
                    t += minutes + this.rng.pick(List.of(0, 0, 0, 15));
                } else {
                    t += this.rng.pick(List.of(15, 30, 45));
                }
            }
        }

        /** Boarding and daycare: all day, by the front desk (they take no professional's time). */
        private void boarders(Unit unit, OpenHours hours, long base, long distance) {
            var desk = reception(unit.id());
            var boarders = this.rng.integer(distance <= 0 ? 1 : 0, distance <= 0 ? 7 : 3);
            for (var i = 0; i < boarders; i++) {
                var service = this.rng.pick(this.byCategory.get("boarding"));
                var start = hours.opens() + this.rng.pick(List.of(0, 30, 60));
                push(unit, this.rng.pick(this.groomPets.get(unit.id())), List.of(service), desk, base + start, base
                        + Math.min(hours.closes(), start + service.minutes()));
            }
        }

        /** Whether a user takes visits: a veterinarian or a groomer. */
        private static boolean serves(Staff user) {
            return user.profile() == Profile.VETERINARIAN || user.profile() == Profile.GROOMER;
        }

        Staff reception(long unitId) {
            return this.users.stream()
                    .filter(user -> user.profile() == Profile.RECEPTIONIST && user.unitIds()
                            .contains(unitId))
                    .findFirst()
                    .orElse(this.users.get(0));
        }

        void push(Unit unit, SeedPeople.Pet pet, List<Service> chosen, Staff professional, long start, long end) {
            var desk = reception(unit.id());
            var status = statusOf(start, end);
            var events = new ArrayList<Event>();
            var booked = start - this.rng.integer(1, 20) * 1440L - this.rng.integer(0, 600);
            events.add(new Event(dateTimeOfAbs(Math.min(booked, this.nowAbs - 60)), "scheduled", desk.id(), EMPTY));
            if ("cancelled".equals(status)) {
                events.add(new Event(dateTimeOfAbs(Math.min(start - this.rng.integer(60, 2000), this.nowAbs - 30)),
                        "cancelled", desk.id(), CANCELLED_BY_OWNER));
            } else {
                var times = new long[] { start - 1440 + this.rng.integer(0, 240), start, end,
                        end + this.rng.integer(10, 40) };
                var last = FLOW.indexOf(status);
                for (var i = 0; i <= last; i++) {
                    var step = FLOW.get(i);
                    var who = "in_progress".equals(step) || "ready".equals(step) ? professional.id() : desk.id();
                    events.add(new Event(dateTimeOfAbs(Math.min(times[i], this.nowAbs)), step, who, EMPTY));
                }
            }
            var visit = new Visit(this.visits.size() + 1L, unit.id(), pet.id(), chosen.stream()
                    .map(Service::id)
                    .toList(), professional.id(), dateTimeOfAbs(start), dateTimeOfAbs(end), status,
                    this.rng.pick(NOTES), List.copyOf(events));
            this.visits.add(visit);
            if ("consultation".equals(chosen.get(0)
                    .category()) && ("picked_up".equals(status) || "ready".equals(status))) {
                this.notes.add(noteOf(this.notes.size() + 1L, visit, pet));
            }
        }

        String statusOf(long start, long end) {
            if (end <= this.nowAbs) {
                if (this.rng.chance(0.06)) {
                    return "cancelled";
                }
                return this.nowAbs - end < 60 ? "ready" : "picked_up";
            }
            if (start <= this.nowAbs) {
                return "in_progress";
            }
            if (this.rng.chance(0.03)) {
                return "cancelled";
            }
            return start - this.nowAbs < 2 * 1440 && this.rng.chance(0.65) ? "confirmed" : "scheduled";
        }

        Note noteOf(long id, Visit visit, SeedPeople.Pet pet) {
            var complaint = this.rng.pick(COMPLAINTS);
            var weight = pet.weights()
                    .isEmpty() ? null
                            : pet.weights()
                                    .getLast();
            var celsius = 37.8 + this.rng.next() * 1.6;
            var conduct = this.rng.pick(CONDUCTS);
            var html = new Text(html("en", complaint.en(), celsius, weight, conduct.en()),
                    html("pt", complaint.pt(), celsius, weight, conduct.pt()),
                    html("it", complaint.it(), celsius, weight, conduct.it()));
            return new Note(id, pet.id(), visit.start(), visit.professionalId(), html);
        }

        /** A consultation's note, in a language: the complaint, the exam, the conduct. */
        private static String html(String language, String complaint, double celsius, SeedPeople.Weight weight,
                String conduct) {
            return "<p><strong>" + label("complaint", language) + ":</strong> " + complaint + ".</p>"
                    + "<p><strong>" + label("exam", language) + ":</strong> " + label("temperature", language) + " "
                    + number(language, celsius) + " °C"
                    + (weight != null
                            ? ", " + label("weight", language) + " " + number(language, weight.grams() / 1000.0)
                                    + " kg"
                            : "")
                    + "; " + label("mucosa", language) + ".</p>"
                    + "<p><strong>" + label("conduct", language) + ":</strong> " + conduct + "</p>";
        }

        private static String label(String key, String language) {
            var text = NOTE_LABELS.get(key);
            return switch (language) {
            case "pt" -> text.pt();
            case "it" -> text.it();
            default -> text.en();
            };
        }

        /** One decimal, as JavaScript's {@code toFixed(1)}; a decimal comma in Portuguese and Italian. */
        // the double's exact value, as toFixed rounds it (0.15 is 0.1): BigDecimal.valueOf would round its
        // shortest text
        @SuppressWarnings("java:S2111")
        private static String number(String language, double value) {
            var text = new BigDecimal(value).setScale(1, RoundingMode.HALF_UP)
                    .toPlainString();
            return "en".equals(language) ? text : text.replace('.', ',');
        }
    }

    static Schedule generate(SeedContext ctx, List<Staff> users, SeedPeople.People people) {
        var units = units(ctx.anchor());
        var services = services();
        var gen = new Generation(ctx, users, units, services, people);
        var anchorDay = ctx.anchor()
                .toEpochDay();
        for (var day = ctx.first()
                .toEpochDay(); day <= ctx.last()
                        .toEpochDay(); day++) {
            gen.day(units, day, anchorDay);
        }
        return new Schedule(units, services, List.copyOf(gen.visits), List.copyOf(gen.notes));
    }

    // :: Loading

    /** Loads the units' hours and holidays, the services, the visits and the medical notes; answers their counts. */
    static int[] load(org.jooq.DSLContext dsl, Schedule schedule) {
        var h = br.com.wdc.petshop.persistence.scheme.Tables.EN_UNIT_HOURS;
        var y = br.com.wdc.petshop.persistence.scheme.Tables.EN_UNIT_HOLIDAY;
        var sv = br.com.wdc.petshop.persistence.scheme.Tables.EN_SERVICE;
        var sp = br.com.wdc.petshop.persistence.scheme.Tables.EN_SERVICE_PRICE;
        var v = br.com.wdc.petshop.persistence.scheme.Tables.EN_VISIT;
        var vs = br.com.wdc.petshop.persistence.scheme.Tables.EN_VISIT_SERVICE;
        var ve = br.com.wdc.petshop.persistence.scheme.Tables.EN_VISIT_EVENT;
        var mn = br.com.wdc.petshop.persistence.scheme.Tables.EN_MEDICAL_NOTE;
        var hours = new ArrayList<Object[]>();
        var holidays = new ArrayList<Object[]>();
        for (var unit : schedule.units()) {
            unit.hours()
                    .forEach((weekday, times) -> hours.add(new Object[] { unit.id(), weekday, times[0], times[1] }));
            unit.holidays()
                    .forEach(day -> holidays.add(new Object[] { unit.id(), day }));
        }
        SeedLoad.rows(dsl, h, List.of(h.UNIT_ID, h.WEEKDAY, h.OPENS_AT, h.CLOSES_AT), hours, java.util.Arrays::asList);
        SeedLoad.rows(dsl, y, List.of(y.UNIT_ID, y.DAY), holidays, java.util.Arrays::asList);
        SeedLoad.rows(dsl, sv, List.of(sv.ID, sv.CATEGORY, sv.NAME, sv.NAME_PT, sv.NAME_IT, sv.MINUTES, sv.COLOR),
                schedule.services(), row -> java.util.Arrays.asList(row.id(), row.category()
                        .toUpperCase(java.util.Locale.ROOT),
                        row.name()
                                .en(),
                        row.name()
                                .pt(),
                        row.name()
                                .it(),
                        row.minutes(), row.color()));
        var prices = new ArrayList<Object[]>();
        var sizes = List.of("S", "M", "L", "XL");
        for (var service : schedule.services()) {
            for (var i = 0; i < sizes.size(); i++) {
                prices.add(new Object[] { service.id(), sizes.get(i), service.prices()[i] });
            }
        }
        SeedLoad.rows(dsl, sp, List.of(sp.SERVICE_ID, sp.SIZE, sp.CENTS), prices, java.util.Arrays::asList);
        SeedLoad.rows(dsl, v, List.of(v.ID, v.UNIT_ID, v.PET_ID, v.PROFESSIONAL_ID, v.STARTS_AT, v.ENDS_AT, v.STATUS,
                v.NOTES, v.NOTES_PT, v.NOTES_IT), schedule.visits(),
                row -> java.util.Arrays.asList(row.id(), row
                        .unitId(), row.petId(), row.professionalId(), row.start(), row.end(),
                        row.status()
                                .toUpperCase(java.util.Locale.ROOT),
                        row.notes()
                                .en(),
                        row.notes()
                                .pt(),
                        row.notes()
                                .it()));
        var lines = new ArrayList<Object[]>();
        var events = new ArrayList<Object[]>();
        for (var visit : schedule.visits()) {
            for (var i = 0; i < visit.serviceIds()
                    .size(); i++) {
                lines.add(new Object[] { visit.id(), i + 1, visit.serviceIds()
                        .get(i) });
            }
            for (var i = 0; i < visit.events()
                    .size(); i++) {
                var event = visit.events()
                        .get(i);
                events.add(new Object[] { visit.id(), i + 1, event.at(), event.status()
                        .toUpperCase(java.util.Locale.ROOT), event.userId(),
                        event.note()
                                .en(),
                        event.note()
                                .pt(),
                        event.note()
                                .it() });
            }
        }
        SeedLoad.rows(dsl, vs, List.of(vs.VISIT_ID, vs.POSITION, vs.SERVICE_ID), lines, java.util.Arrays::asList);
        SeedLoad.rows(dsl, ve, List.of(ve.VISIT_ID, ve.POSITION, ve.HAPPENED_AT, ve.STATUS, ve.USER_ID, ve.NOTE,
                ve.NOTE_PT, ve.NOTE_IT), events, java.util.Arrays::asList);
        SeedLoad.rows(dsl, mn, List.of(mn.ID, mn.PET_ID, mn.WRITTEN_AT, mn.VET_ID, mn.HTML, mn.HTML_PT, mn.HTML_IT),
                schedule.notes(), row -> java.util.Arrays.asList(row.id(), row.petId(), row.date(), row.vetId(), row
                        .html()
                        .en(),
                        row.html()
                                .pt(),
                        row.html()
                                .it()));
        SeedLoad.sequenceAfter(dsl, "sq_service", "en_service");
        SeedLoad.sequenceAfter(dsl, "sq_visit", "en_visit");
        SeedLoad.sequenceAfter(dsl, "sq_medical_note", "en_medical_note");
        return new int[] { schedule.services()
                .size(),
                schedule.visits()
                        .size(),
                schedule.notes()
                        .size() };
    }

    /** The unit a professional works at on a day: those with two alternate. */
    static long workUnitOf(Staff user, LocalDate date) {
        return user.unitIds()
                .get(Math.floorMod(date.toEpochDay(), user.unitIds()
                        .size()));
    }

    static long absMinutes(LocalDateTime at) {
        return at.toLocalDate()
                .toEpochDay() * 1440 + at.getHour() * 60L + at.getMinute();
    }

    static LocalDateTime dateTimeOfAbs(long minutes) {
        var day = Math.floorDiv(minutes, 1440);
        var inDay = minutes - day * 1440;
        return LocalDate.ofEpochDay(day)
                .atTime((int) (inDay / 60), (int) (inDay % 60));
    }

    // :: Medical notes

    private static final List<Text> COMPLAINTS = List.of(
            new Text("itching", "coceira", "prurito"),
            new Text("loss of appetite", "falta de apetite", "inappetenza"),
            new Text("vomiting", "vômito", "vomito"),
            new Text("diarrhea", "diarreia", "diarrea"),
            new Text("cough", "tosse", "tosse"),
            new Text("ear infection", "otite", "otite"),
            new Text("limping", "claudicação", "zoppia"),
            new Text("routine checkup", "check-up de rotina", "check-up di routine"),
            new Text("hair loss", "queda de pelos", "perdita di pelo"),
            new Text("skin sores", "feridas na pele", "ferite sulla pelle"));

    private static final List<Text> CONDUCTS = List.of(
            new Text("Antihistamine prescribed for 7 days.", "Prescrito antialérgico por 7 dias.",
                    "Prescritto antistaminico per 7 giorni."),
            new Text("Complete blood count ordered.", "Solicitado hemograma completo.", "Richiesto emocromo completo."),
            new Text("Ear cleaning and ear drops.", "Limpeza auricular e gotas otológicas.",
                    "Pulizia auricolare e gocce otologiche."),
            new Text("Bland diet for 3 days.", "Dieta leve por 3 dias.", "Dieta leggera per 3 giorni."),
            new Text("No abnormalities; keep routine.", "Sem alterações; manter rotina.",
                    "Nessuna alterazione; mantenere la routine."),
            new Text("Follow-up scheduled in 15 days.", "Agendado retorno em 15 dias.",
                    "Controllo fissato tra 15 giorni."),
            new Text("Weekly medicated bath recommended.", "Indicado banho medicamentoso semanal.",
                    "Consigliato bagno medicato settimanale."));

    private static final Map<String, Text> NOTE_LABELS = Map.of(
            "complaint", new Text("Complaint", "Queixa", "Motivo della visita"),
            "exam", new Text("Physical exam", "Exame físico", "Esame obiettivo"),
            "temperature", new Text("temperature", "temperatura", "temperatura"),
            // the TypeScript seed has the English word in every language: corrected here, and in the golden record
            "weight", new Text("weight", "peso", "peso"),
            "mucosa", new Text("mucous membranes pink", "mucosas normocoradas", "mucose rosee"),
            "conduct", new Text("Plan", "Conduta", "Terapia"));
}
