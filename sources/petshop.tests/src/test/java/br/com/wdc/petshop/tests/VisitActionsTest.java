package br.com.wdc.petshop.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;

import br.com.wdc.framework.api.ActionRunner;
import br.com.wdc.framework.api.Api;
import br.com.wdc.framework.api.ApiError;
import br.com.wdc.framework.api.ApiException;
import br.com.wdc.petshop.api.pet.PetQuery;
import br.com.wdc.petshop.api.service.ServiceQuery;
import br.com.wdc.petshop.api.service.ServiceStructs.ServiceCategory;
import br.com.wdc.petshop.api.service.ServiceStructs.ServiceRow;
import br.com.wdc.petshop.api.visit.FreeSlotQuery;
import br.com.wdc.petshop.api.visit.FreeSlotQuery.FreeSlot;
import br.com.wdc.petshop.api.visit.OpeningHoursQuery;
import br.com.wdc.petshop.api.visit.VisitCreate;
import br.com.wdc.petshop.api.visit.VisitEventCreate;
import br.com.wdc.petshop.api.visit.VisitGet;
import br.com.wdc.petshop.api.visit.VisitQuery;
import br.com.wdc.petshop.api.visit.VisitStructs;
import br.com.wdc.petshop.api.visit.VisitStructs.NewVisit;
import br.com.wdc.petshop.api.visit.VisitStructs.VisitChanges;
import br.com.wdc.petshop.api.visit.VisitStructs.VisitEventFields;
import br.com.wdc.petshop.api.visit.VisitStructs.VisitEventRow;
import br.com.wdc.petshop.api.visit.VisitStructs.VisitRow;
import br.com.wdc.petshop.api.visit.VisitStructs.VisitStatus;
import br.com.wdc.petshop.api.visit.VisitUpdate;
import br.com.wdc.petshop.presentation.presenter.account.signin.SignInScope;
import org.junit.After;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

/**
 * The schedule's actions (subject {@code visit}): the hours, the free times, the booking and its rules, the
 * rescheduling and the status machine. The seed fills the schedule around today: a booking goes two weeks ahead, on a
 * free time the action itself finds.
 */
public class VisitActionsTest {

    /** Bruno, the front desk, and Natália, a veterinarian, work at unit 1 alone. */
    static final long UNIT = 1L;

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

    /** The first weekday from two weeks ahead the unit is open on. */
    private static LocalDate openDay(ActionRunner actions) {
        var from = LocalDate.now()
                .plusDays(14);
        var days = actions.run(new OpeningHoursQuery()
                .withUnitId(UNIT)
                .withFrom(from.toString())
                .withTo(from.plusDays(13)
                        .toString()))
                .days();
        return days.stream()
                .filter(day -> day.opensAt() != null && LocalDate.parse(day.day())
                        .getDayOfWeek() != DayOfWeek.SATURDAY)
                .map(day -> LocalDate.parse(day.day()))
                .findFirst()
                .orElseThrow();
    }

    private static ServiceRow service(ActionRunner actions, ServiceCategory category) {
        return actions.run(new ServiceQuery().withCategory(category))
                .services()
                .get(0);
    }

    private static long pet(ActionRunner actions) {
        return actions.run(new PetQuery().withSize(1))
                .page()
                .items()
                .get(0)
                .id();
    }

    private static FreeSlot slotOf(ActionRunner actions, LocalDate day, long serviceId, long professionalId) {
        return actions.run(new FreeSlotQuery()
                .withUnitId(UNIT)
                .withDate(day.toString())
                .withServiceIds(List.of(serviceId))
                .withProfessionalId(professionalId))
                .slots()
                .get(0);
    }

    private static long userId(ActionRunner actions, String login) {
        return actions.run(new br.com.wdc.petshop.api.user.UserQuery())
                .users()
                .stream()
                .filter(user -> login.equals(user.login()))
                .findFirst()
                .orElseThrow()
                .id();
    }

    @Test
    public void theHours_byWeekday_closedOnSundaysAndHolidays() {
        var desk = as("bruno");
        var days = desk.run(new OpeningHoursQuery()
                .withUnitId(UNIT)
                .withFrom("2026-12-20")
                .withTo("2026-12-26"))
                .days();
        assertEquals(7, days.size());
        assertNull(days.get(0)
                .opensAt()); // a Sunday
        assertEquals("08:00", days.get(1)
                .opensAt());
        assertEquals("18:00", days.get(1)
                .closesAt());
        assertNull(days.get(5)
                .opensAt()); // Christmas
        assertEquals("14:00", days.get(6)
                .closesAt()); // a Saturday
        assertFails(VisitStructs.Error.RANGE_ORDER, () -> desk.run(new OpeningHoursQuery()
                .withFrom("2026-12-20")
                .withTo("2026-12-19")));
        assertFails(VisitStructs.Error.RANGE_MAX, () -> desk.run(new OpeningHoursQuery()
                .withFrom("2026-01-01")
                .withTo("2026-03-31")));
        // the visits: a week at most, the schedule's
        assertNotNull(desk.run(new VisitQuery()
                .withUnitId(UNIT)
                .withFrom("2026-12-20")
                .withTo("2026-12-26"))
                .visits());
        assertFails(VisitStructs.Error.RANGE_MAX, () -> desk.run(new VisitQuery()
                .withUnitId(UNIT)
                .withFrom("2026-12-20")
                .withTo("2026-12-27")));
        assertFails(VisitStructs.Error.UNIT_NOT_YOURS, () -> desk.run(new OpeningHoursQuery().withUnitId(2L)));
    }

    @Test
    public void aBooking_onAFreeTime_takesIt_andTheRulesOfATime() {
        var desk = as("bruno");
        var day = openDay(desk);
        var consultation = service(desk, ServiceCategory.CONSULTATION);
        var bath = service(desk, ServiceCategory.BATH);
        var natalia = userId(desk, "natalia");
        var sandra = userId(desk, "sandra");
        var pet = pet(desk);
        var slot = slotOf(desk, day, consultation.id(), natalia);
        assertEquals(natalia, slot.professionalId()
                .longValue());

        var visit = desk.run(new VisitCreate().withVisit(new NewVisit(UNIT, pet, List.of(consultation.id()), natalia,
                slot.start(), "Primeira consulta")))
                .visit();
        assertEquals(VisitStatus.SCHEDULED, visit.status());
        assertEquals(slot.start(), visit.start());
        assertEquals(slot.end(), visit.end());
        assertEquals(ServiceCategory.CONSULTATION, visit.category());
        assertEquals(List.of(consultation.name()), visit.serviceNames());
        assertEquals("Primeira consulta", visit.notes());
        assertEquals(1, visit.events()
                .size());
        assertEquals("Bruno Carvalho", visit.events()
                .get(0)
                .userName());
        assertTrue(visit.price() > 0);
        assertFalse(desk.run(new FreeSlotQuery()
                .withUnitId(UNIT)
                .withDate(day.toString())
                .withServiceIds(List.of(consultation.id()))
                .withProfessionalId(natalia))
                .slots()
                .stream()
                .anyMatch(free -> free.start()
                        .equals(slot.start())));

        // the rules of a time
        assertFails(VisitStructs.Error.OVERLAP, () -> desk.run(new VisitCreate().withVisit(new NewVisit(UNIT, pet, List
                .of(consultation.id()), natalia, slot.start(), ""))));
        assertFails(VisitStructs.Error.MIXED_PROFESSIONALS, () -> desk.run(new VisitCreate().withVisit(new NewVisit(
                UNIT, pet, List.of(consultation.id(), bath.id()), natalia, slot.start(), ""))));
        assertFails(VisitStructs.Error.NOT_PROVIDED, () -> desk.run(new VisitCreate().withVisit(new NewVisit(UNIT,
                pet, List.of(consultation.id()), sandra, slot.start(), ""))));
        assertFails(VisitStructs.Error.SERVICE_REQUIRED, () -> desk.run(new VisitCreate().withVisit(new NewVisit(UNIT,
                pet, List.of(), natalia, slot.start(), ""))));
        assertFails(VisitStructs.Error.OUTSIDE_HOURS, () -> desk.run(new VisitCreate().withVisit(new NewVisit(UNIT,
                pet, List.of(consultation.id()), natalia, day + "T07:00", ""))));
        var sunday = day.with(java.time.temporal.TemporalAdjusters.next(DayOfWeek.SUNDAY));
        assertFails(VisitStructs.Error.CLOSED, () -> desk.run(new VisitCreate().withVisit(new NewVisit(UNIT, pet, List
                .of(consultation.id()), natalia, sunday + "T10:00", ""))));
        assertFails(VisitStructs.Error.PAST, () -> desk.run(new VisitCreate().withVisit(new NewVisit(UNIT, pet, List
                .of(consultation.id()), natalia, "2020-01-06T10:00", ""))));
        assertFails(VisitStructs.Error.UNIT_NOT_YOURS, () -> desk.run(new VisitCreate().withVisit(new NewVisit(2L,
                pet, List.of(consultation.id()), natalia, slot.start(), ""))));

        // the schedule shows it; the groomer sees their own
        var shown = desk.run(new VisitQuery()
                .withUnitId(UNIT)
                .withFrom(day.toString())
                .withStatuses(List.of(VisitStatus.SCHEDULED)))
                .visits();
        assertTrue(shown.stream()
                .anyMatch(row -> row.id()
                        .equals(visit.id())));
        assertTrue(desk.run(new VisitQuery()
                .withUnitId(UNIT)
                .withFrom(day.toString())
                .withCategory(ServiceCategory.BATH))
                .visits()
                .stream()
                .allMatch(row -> row.category() == ServiceCategory.BATH));
        assertTrue(as("sandra").run(new VisitQuery().withFrom(day.toString()))
                .visits()
                .stream()
                .allMatch(row -> row.professionalId() == sandra));

        // the cashier does not book
        assertFails(Api.Error.FORBIDDEN, () -> as("kleber").run(new VisitCreate().withVisit(new NewVisit(UNIT, pet,
                List.of(consultation.id()), natalia, slot.start(), ""))));
    }

    @Test
    public void aVisit_rescheduledAndMovedThroughItsStatuses() {
        var desk = as("bruno");
        var day = openDay(desk).plusDays(1);
        while (desk.run(new OpeningHoursQuery()
                .withUnitId(UNIT)
                .withFrom(day.toString()))
                .days()
                .get(0)
                .opensAt() == null) {
            day = day.plusDays(1);
        }
        var consultation = service(desk, ServiceCategory.CONSULTATION);
        var natalia = userId(desk, "natalia");
        var first = slotOf(desk, day, consultation.id(), natalia);
        var visit = desk.run(new VisitCreate().withVisit(new NewVisit(UNIT, pet(desk), List.of(consultation.id()),
                natalia, first.start(), "")))
                .visit();
        var id = visit.id();

        // rescheduled: the new start goes into the timeline
        var other = slotOf(desk, day, consultation.id(), natalia);
        var moved = desk.run(new VisitUpdate()
                .withVisitId(id)
                .withChanges(new VisitChanges(other.start(), null, List.of(), null)))
                .visit();
        assertEquals(other.start(), moved.start());
        assertEquals(2, moved.events()
                .size());
        assertTrue(moved.events()
                .get(1)
                .note()
                .contains(other.start()
                        .replace('T', ' ')));

        // the notes alone
        VisitRow noted = desk.run(new VisitUpdate()
                .withVisitId(id)
                .withChanges(new VisitChanges(null, null, List.of(), "  Trazer a carteira  ")))
                .visit();
        assertEquals("Trazer a carteira", noted.notes());
        assertEquals(2, noted.events()
                .size());
        assertFails(VisitStructs.Error.INVALID_NOTES, () -> desk.run(new VisitUpdate()
                .withVisitId(id)
                .withChanges(new VisitChanges(null, null, List.of(), "x".repeat(501)))));

        // the status machine
        assertFails(VisitStructs.Error.TRANSITION, () -> desk.run(new VisitEventCreate()
                .withVisitId(id)
                .withEvent(new VisitEventFields(VisitStatus.READY, ""))));
        assertFails(VisitStructs.Error.INVALID_STATUS, () -> desk.run(new VisitEventCreate()
                .withVisitId(id)
                .withEvent(new VisitEventFields(null, ""))));
        var confirmed = desk.run(new VisitEventCreate()
                .withVisitId(id)
                .withEvent(new VisitEventFields(VisitStatus.CONFIRMED, "Por telefone")))
                .visit();
        assertEquals(VisitStatus.CONFIRMED, confirmed.status());
        assertEquals("Por telefone", confirmed.events()
                .get(2)
                .note());
        desk.run(new VisitEventCreate()
                .withVisitId(id)
                .withEvent(new VisitEventFields(VisitStatus.IN_PROGRESS, "")));
        assertFails(VisitStructs.Error.MOVE_STATUS, () -> desk.run(new VisitUpdate()
                .withVisitId(id)
                .withChanges(new VisitChanges(first.start(), null, List.of(), null))));
        var row = desk.run(new VisitGet().withVisitId(id))
                .visit();
        assertEquals(VisitStatus.IN_PROGRESS, row.status());
        assertEquals(
                List.of(VisitStatus.SCHEDULED, VisitStatus.SCHEDULED, VisitStatus.CONFIRMED, VisitStatus.IN_PROGRESS),
                row.events()
                        .stream()
                        .map(VisitEventRow::status)
                        .toList());
        assertNotNull(row.customerName());
        assertFails(VisitStructs.Error.VISIT_NOT_FOUND, () -> desk.run(new VisitGet().withVisitId(999_999_999L)));
    }
}
