package br.com.wdc.petshop.tests;

import static br.com.wdc.framework.domain.projection.ProjectionValues.PV;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.function.Consumer;

import br.com.wdc.framework.domain.exception.InvalidRequestException;
import br.com.wdc.petshop.domain.AnimalSize;
import br.com.wdc.petshop.domain.PetshopAmbient;
import br.com.wdc.petshop.domain.PetshopTransactions;
import br.com.wdc.petshop.domain.TranslatedText;
import br.com.wdc.petshop.domain.customer.Customer;
import br.com.wdc.petshop.domain.customer.CustomerPhone;
import br.com.wdc.petshop.domain.customer.CustomerRepository;
import br.com.wdc.petshop.domain.customer.CustomerSituation;
import br.com.wdc.petshop.domain.pet.Pet;
import br.com.wdc.petshop.domain.pet.PetCriteria;
import br.com.wdc.petshop.domain.pet.PetRepository;
import br.com.wdc.petshop.domain.service.Service;
import br.com.wdc.petshop.domain.service.ServiceCategory;
import br.com.wdc.petshop.domain.service.ServiceCriteria;
import br.com.wdc.petshop.domain.service.ServicePrice;
import br.com.wdc.petshop.domain.service.ServiceRepository;
import br.com.wdc.petshop.domain.unit.Unit;
import br.com.wdc.petshop.domain.unit.UnitHoliday;
import br.com.wdc.petshop.domain.unit.UnitHours;
import br.com.wdc.petshop.domain.unit.UnitRepository;
import br.com.wdc.petshop.domain.user.User;
import br.com.wdc.petshop.domain.visit.Visit;
import br.com.wdc.petshop.domain.visit.VisitCriteria;
import br.com.wdc.petshop.domain.visit.VisitDayCount;
import br.com.wdc.petshop.domain.visit.VisitEvent;
import br.com.wdc.petshop.domain.visit.VisitRepository;
import br.com.wdc.petshop.domain.visit.VisitService;
import br.com.wdc.petshop.domain.visit.VisitStatus;
import br.com.wdc.petshop.domain.visit.VisitedBreed;
import br.com.wdc.petshop.i18n.PetshopMessages.Language;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

/** The units' hours, the services and the schedule over the seeded database. */
public class ScheduleRepositoryTest {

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

    private static PetshopAmbient in(Language language) {
        return PetshopAmbient.of(language, today);
    }

    private static ServiceRepository services(Language language) {
        return ServiceRepository.BEAN.get()
                .with(in(language));
    }

    private static VisitRepository visits(Language language) {
        return VisitRepository.BEAN.get()
                .with(in(language));
    }

    private static void rolledBack(Consumer<Void> work) {
        PetshopTransactions.BEAN.get()
                .required(tx -> {
                    tx.setRollbackOnly();
                    work.accept(null);
                });
    }

    private static Unit hoursProjection() {
        return UnitRepository.BEAN.get()
                .newProjection()
                .withHours(PV.singletonList(new UnitHours()
                        .withWeekday(PV.i32)
                        .withOpensAt(LocalTime.MIN)
                        .withClosesAt(LocalTime.MIN), null))
                .withHolidays(PV.singletonList(new UnitHoliday().withDay(LocalDate.MIN), null));
    }

    // :: Units

    @Test
    public void aUnit_bringsItsWeek_andItsHolidays() {
        var unit = UnitRepository.BEAN.get()
                .fetchById(1L, hoursProjection());
        assertEquals("closed on Sundays", List.of(1, 2, 3, 4, 5, 6), unit.hours()
                .stream()
                .map(UnitHours::weekday)
                .toList());
        assertEquals(LocalTime.of(8, 0), unit.hours()
                .get(0)
                .opensAt());
        assertEquals("Saturdays to 14:00", LocalTime.of(14, 0), unit.hours()
                .get(5)
                .closesAt());
        var days = unit.holidays()
                .stream()
                .map(UnitHoliday::day)
                .toList();
        assertTrue(days.contains(LocalDate.of(today.getYear(), 12, 25)));
        assertTrue("São Paulo's own", days.contains(LocalDate.of(today.getYear(), 1, 25)));
        assertEquals("by day", days.stream()
                .sorted()
                .toList(), days);
    }

    @Test
    public void aUnitsWeek_isRewrittenWhenItChanges() {
        rolledBack(_ -> {
            var repo = UnitRepository.BEAN.get();
            var before = repo.fetchById(2L, hoursProjection());
            var shorter = repo.fetchById(2L, hoursProjection())
                    .withHours(List.of(new UnitHours()
                            .withWeekday(1)
                            .withOpensAt(LocalTime.of(9, 0))
                            .withClosesAt(LocalTime.of(17, 30))));
            assertTrue(repo.update(shorter, before, hoursProjection()));
            var after = repo.fetchById(2L, hoursProjection());
            assertEquals(1, after.hours()
                    .size());
            assertEquals(LocalTime.of(17, 30), after.hours()
                    .get(0)
                    .closesAt());
            assertEquals("the holidays stay", before.holidays()
                    .size(),
                    after.holidays()
                            .size());
        });
    }

    // :: Services

    @Test
    public void theServices_bringTheirPricesBySize_andTheirNameInTheLanguage() {
        assertEquals(40, services(Language.EN_US).count(new ServiceCriteria()));
        var first = services(Language.PT_BR).fetchById(1L, null);
        assertEquals("Banho tradicional", first.name());
        assertEquals(ServiceCategory.BATH, first.category());
        assertEquals(ServiceCategory.BATH.color(), first.color());
        assertEquals(List.of(AnimalSize.S, AnimalSize.M, AnimalSize.L, AnimalSize.XL), first.prices()
                .stream()
                .map(ServicePrice::size)
                .toList());
        assertEquals(List.of(4500, 6100, 8200, 11100), first.prices()
                .stream()
                .map(ServicePrice::cents)
                .toList());
        assertEquals(6,
                services(Language.EN_US).count(new ServiceCriteria().withCategory(ServiceCategory.CONSULTATION)));
    }

    @Test
    public void aServiceAVisitUses_isNotDeleted_andANewOneIs() {
        var services = services(Language.EN_US);
        var booked = new ServiceCriteria().withServiceId(1L);
        assertThrows(InvalidRequestException.class, () -> services.delete(booked));
        rolledBack(_ -> {
            var service = new Service()
                    .withCategory(ServiceCategory.BEAUTY_CARE)
                    .withName("Perfume")
                    .withMinutes(10)
                    .withPrices(List.of(new ServicePrice()
                            .withSize(AnimalSize.S)
                            .withCents(1000)));
            assertTrue(services(Language.PT_BR).insert(service));
            assertEquals("the category's color", ServiceCategory.BEAUTY_CARE.color(),
                    services(Language.EN_US).fetchById(
                            service.id(), null)
                            .color());
            assertEquals(1, services(Language.EN_US).delete(new ServiceCriteria().withServiceId(service.id())));
            assertNull(services(Language.EN_US).fetchById(service.id(), null));
        });
    }

    // :: Visits

    @Test
    public void aVisit_bringsItsServices_andItsTimeline_inTheLanguage() {
        var projection = visits(Language.PT_BR).newProjection()
                .withServices(PV.singletonList(new VisitService()
                        .withPosition(PV.i32)
                        .withService(new Service()
                                .withId(PV.i64)
                                .withName(PV.str)),
                        null))
                .withEvents(PV.singletonList(new VisitEvent()
                        .withPosition(PV.i32)
                        .withAt(LocalDateTime.MIN)
                        .withStatus(VisitStatus.SCHEDULED)
                        .withUser(new User().withId(PV.i64))
                        .withNote(PV.str), null));
        var cancelled = visits(Language.PT_BR).fetch(new VisitCriteria()
                .withStatus(VisitStatus.CANCELLED)
                .withProjection(projection), 0, 1)
                .get(0);
        assertFalse(cancelled.services()
                .isEmpty());
        assertEquals(List.of(VisitStatus.SCHEDULED, VisitStatus.CANCELLED), cancelled.events()
                .stream()
                .map(VisitEvent::status)
                .toList());
        assertEquals("Cancelado pelo tutor.", cancelled.events()
                .get(1)
                .note());
        assertEquals("Cancelled by the owner.", visits(Language.EN_US).fetch(new VisitCriteria()
                .withVisitId(cancelled.id())
                .withProjection(projection))
                .get(0)
                .events()
                .get(1)
                .note());
    }

    @Test
    public void theSchedulesOrder_isByStartThenProfessional() {
        var monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        var day = visits(Language.EN_US).fetch(new VisitCriteria()
                .withUnitId(1L)
                .withStart(start -> start.between(monday.atStartOfDay(), monday.atTime(23, 59)))
                .withOrderBy(VisitCriteria.OrderBy.BY_START), 0, 500);
        assertFalse(day.isEmpty());
        for (var i = 1; i < day.size(); i++) {
            var a = day.get(i - 1);
            var b = day.get(i);
            assertTrue(!a.start()
                    .isAfter(b.start()));
            if (a.start()
                    .equals(b.start())) {
                assertTrue(a.professional()
                        .id() <= b.professional()
                                .id());
            }
        }
    }

    @Test
    public void aVisitsTimeline_growsByPosition() {
        rolledBack(_ -> {
            var repo = visits(Language.IT_IT);
            var visit = new Visit()
                    .withUnit(new Unit().withId(1L))
                    .withPet(new Pet().withId(1L))
                    .withProfessional(new User().withId(14L))
                    .withStart(today.atTime(10, 0))
                    .withEnd(today.atTime(10, 30))
                    .withStatus(VisitStatus.SCHEDULED)
                    .withNotes("")
                    .withServices(List.of(new VisitService().withService(new Service().withId(26L))))
                    .withEvents(List.of(new VisitEvent()
                            .withAt(today.atTime(8, 0))
                            .withStatus(VisitStatus.SCHEDULED)
                            .withUser(new User().withId(2L))
                            .withNoteTexts(new TranslatedText("Moved by the clinic.", "Remarcada pela clínica.",
                                    "Spostata dalla clinica."))));
            assertTrue(repo.insert(visit));
            var projection = repo.newProjection()
                    .withEvents(PV.singletonList(new VisitEvent()
                            .withAt(LocalDateTime.MIN)
                            .withStatus(VisitStatus.SCHEDULED)
                            .withUser(new User().withId(PV.i64))
                            .withNote(PV.str), null));
            var read = repo.fetchById(visit.id(), projection);
            assertEquals("every language's column", "Remarcada pela clínica.",
                    visits(Language.PT_BR).fetchById(visit.id(),
                            projection)
                            .events()
                            .get(0)
                            .note());
            assertEquals("Spostata dalla clinica.", read.events()
                    .get(0)
                    .note());

            var confirmed = repo.fetchById(visit.id(), projection)
                    .withStatus(VisitStatus.CONFIRMED)
                    .withEvents(List.of(read.events()
                            .get(0),
                            new VisitEvent()
                                    .withAt(today.atTime(9, 0))
                                    .withStatus(VisitStatus.CONFIRMED)
                                    .withUser(new User().withId(2L))
                                    .withNote("Confermata")));
            assertTrue(repo.update(confirmed, read, projection));
            var after = repo.fetchById(visit.id(), projection);
            assertEquals(VisitStatus.CONFIRMED, after.status());
            assertEquals(List.of(VisitStatus.SCHEDULED, VisitStatus.CONFIRMED), after.events()
                    .stream()
                    .map(VisitEvent::status)
                    .toList());
            assertEquals("a new event fills the default too", "Confermata", visits(Language.EN_US).fetchById(visit.id(),
                    projection)
                    .events()
                    .get(1)
                    .note());

            var undone = repo.fetchById(visit.id(), projection)
                    .withEvents(List.of(after.events()
                            .get(0)));
            assertTrue(repo.update(undone, after, projection));
            assertEquals(1, repo.fetchById(visit.id(), projection)
                    .events()
                    .size());
            assertEquals(1, repo.delete(new VisitCriteria().withVisitId(visit.id())));
        });
    }

    // :: The reports' aggregates

    @Test
    public void theCountsByDay_addUpToTheVisits() {
        var week = new VisitCriteria()
                .withUnitId(2L)
                .withStart(start -> start.between(today.minusDays(7)
                        .atStartOfDay(), today.atStartOfDay()));
        var counts = visits(Language.EN_US).countsByDay(week);
        assertFalse(counts.isEmpty());
        assertEquals(visits(Language.EN_US).count(week), counts.stream()
                .mapToLong(VisitDayCount::count)
                .sum());
        var days = counts.stream()
                .map(VisitDayCount::day)
                .toList();
        assertEquals("by day", days.stream()
                .sorted()
                .toList(), days);
    }

    @Test
    public void theServiceLines_countEveryLine_bySize() {
        var month = new VisitCriteria().withStart(start -> start.between(today.minusDays(30)
                .atStartOfDay(), today.atStartOfDay()));
        var lines = visits(Language.EN_US).serviceLines(month);
        var visitsOfMonth = visits(Language.EN_US).count(month);
        var total = lines.stream()
                .mapToLong(line -> line.lines())
                .sum();
        assertTrue("one line or two a visit", total >= visitsOfMonth && total <= 2L * visitsOfMonth);
        var units = lines.stream()
                .map(line -> line.unitId())
                .toList();
        assertEquals("by unit", units.stream()
                .sorted()
                .toList(), units);
    }

    @Test
    public void theVisitedPets_areCountedOncePerBreed() {
        var breeds = visits(Language.EN_US).visitedPetsByBreed(new VisitCriteria().withUnitId(3L));
        assertFalse(breeds.isEmpty());
        var pets = breeds.stream()
                .mapToLong(VisitedBreed::pets)
                .sum();
        assertTrue(pets <= PetRepository.BEAN.get()
                .with(in(Language.EN_US))
                .count(new PetCriteria()));
    }

    // :: The customer's situation

    @Test
    public void aVisit_keepsALongRegisteredCustomerActive() {
        rolledBack(_ -> {
            var customers = CustomerRepository.BEAN.get()
                    .with(in(Language.EN_US));
            var customer = new Customer()
                    .withName("Antigo")
                    .withCpf("52998224725")
                    .withEmail("antigo@petmail.example")
                    .withCep("01310100")
                    .withAddress("Avenida Paulista, 1 — Bela Vista")
                    .withMarketing(false)
                    .withBalance(0)
                    .withCreatedAt(today.minusDays(400)
                            .atTime(9, 0))
                    .withUnit(new Unit().withId(1L))
                    .withPhones(List.of(new CustomerPhone().withPhone("11900000000")));
            customers.insert(customer);
            var projection = customers.newProjection()
                    .withSituation(CustomerSituation.ACTIVE);
            assertEquals(CustomerSituation.INACTIVE, customers.fetchById(customer.id(), projection)
                    .situation());
            var pet = PetRepository.BEAN.get()
                    .with(in(Language.EN_US))
                    .fetchById(1L, null)
                    .withId(null)
                    .withCustomer(customer)
                    .withFather(null)
                    .withMother(null);
            PetRepository.BEAN.get()
                    .with(in(Language.EN_US))
                    .insert(pet);
            visits(Language.EN_US).insert(new Visit()
                    .withUnit(new Unit().withId(1L))
                    .withPet(pet)
                    .withProfessional(new User().withId(14L))
                    .withStart(today.minusDays(10)
                            .atTime(10, 0))
                    .withEnd(today.minusDays(10)
                            .atTime(10, 30))
                    .withStatus(VisitStatus.PICKED_UP)
                    .withNotes(""));
            assertEquals(CustomerSituation.ACTIVE, customers.fetchById(customer.id(), projection)
                    .situation());
        });
    }
}
