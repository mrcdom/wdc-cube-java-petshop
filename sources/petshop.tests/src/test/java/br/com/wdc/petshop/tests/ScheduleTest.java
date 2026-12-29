package br.com.wdc.petshop.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;

import br.com.wdc.petshop.api.pet.PetQuery;
import br.com.wdc.petshop.api.service.ServiceQuery;
import br.com.wdc.petshop.api.service.ServiceStructs.ServiceCategory;
import br.com.wdc.petshop.api.user.UserQuery;
import br.com.wdc.petshop.api.user.UserStructs.Profile;
import br.com.wdc.petshop.api.visit.FreeSlotQuery;
import br.com.wdc.petshop.api.visit.OpeningHoursQuery;
import br.com.wdc.petshop.api.visit.VisitCreate;
import br.com.wdc.petshop.api.visit.VisitStructs.NewVisit;
import br.com.wdc.petshop.api.visit.VisitStructs.VisitStatus;
import br.com.wdc.petshop.presentation.component.customerpicker.CustomerPickerScope;
import br.com.wdc.petshop.presentation.presenter.account.signin.SignInScope;
import br.com.wdc.petshop.presentation.presenter.restricted.RestrictedScope;
import br.com.wdc.petshop.presentation.presenter.restricted.schedule.ScheduleKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.schedule.ScheduleScope;
import br.com.wdc.petshop.presentation.presenter.restricted.schedule.ScheduleScope.Card;
import br.com.wdc.petshop.presentation.presenter.restricted.schedule.ScheduleSpan;
import br.com.wdc.petshop.presentation.presenter.restricted.schedule.newvisit.ScheduleNewScope;
import br.com.wdc.petshop.presentation.presenter.restricted.schedule.visit.ScheduleVisitScope;
import org.junit.After;
import org.junit.AfterClass;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

/** The schedule, its new booking's wizard and its visit's dialog, on a test host over a server of their own. */
public class ScheduleTest {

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

    @Before
    public void start() {
        this.app = new PetshopTestApplication();
    }

    @After
    public void stop() {
        this.app.release();
    }

    @Test
    public void theSchedule_aDayOrAWeek_itsFiltersInTheAddress() {
        signIn("bruno");
        this.app.flip("schedule");
        assertSame(ScheduleKeys.PLACE, this.app.lastPlace());
        var s = schedule();
        assertEquals(LocalDate.now(), s.today.get());
        assertTrue(s.canCreate.get());
        assertTrue(s.canFilterProfessional.get());
        assertFalse(s.professionals.get()
                .isEmpty());
        assertEquals(7, s.kinds.get()
                .size());
        assertTrue(s.columns.get()
                .stream()
                .allMatch(column -> column.id.startsWith("p")));

        s.onPickView.run(ScheduleSpan.WEEK);
        assertEquals("schedule?ag-view=week", address());
        assertEquals(7, s.columns.get()
                .size());
        assertEquals(LocalDate.now()
                .with(DayOfWeek.MONDAY)
                .toString(),
                s.columns.get()
                        .get(0).day);
        assertTrue("closed on Sundays", s.columns.get()
                .get(6).closed);

        s.onPickView.run(ScheduleSpan.DAY);
        s.onShift.run(1);
        var tomorrow = LocalDate.now()
                .plusDays(1)
                .toString();
        assertEquals("schedule?ag-date=" + tomorrow, address());
        s.onToday.run();
        assertEquals("schedule", address());

        var natalia = userId("natalia");
        s.onPickProfessional.run(natalia);
        assertEquals("schedule?ag-professional=" + natalia, address());
        assertEquals(1, s.columns.get()
                .size());
        assertEquals("Natália Campos", s.columns.get()
                .get(0).title);
        s.onPickProfessional.run(0L);
        s.onPickKind.run(ServiceCategory.BATH);
        assertTrue(s.columns.get()
                .stream()
                .flatMap(column -> column.cards.stream())
                .allMatch(card -> card.color != null));
        assertEquals("schedule?ag-kind=bath", address());
    }

    @Test
    public void aCard_droppedOnAnotherTime_andItsStatusMoved() {
        signIn("bruno");
        var day = openDay();
        var natalia = userId("natalia");
        var consultation = this.app.actions()
                .run(new ServiceQuery().withCategory(ServiceCategory.CONSULTATION))
                .services()
                .get(0);
        var slots = this.app.actions()
                .run(new FreeSlotQuery()
                        .withUnitId(UNIT)
                        .withDate(day.toString())
                        .withServiceIds(List.of(consultation.id()))
                        .withProfessionalId(natalia))
                .slots();
        var visit = this.app.actions()
                .run(new VisitCreate().withVisit(new NewVisit(UNIT, pet(), List.of(consultation.id()), natalia, slots
                        .get(0)
                        .start(), "")))
                .visit();
        this.app.flip("schedule?ag-date=" + day);
        var s = schedule();
        var card = cardOf(s, visit.id());
        assertTrue(card.movable);
        assertEquals(List.of(VisitStatus.CONFIRMED, VisitStatus.IN_PROGRESS, VisitStatus.CANCELLED), card.steps);

        // dropped on a free time
        var target = slots.get(slots.size() - 1)
                .start();
        var minute = Integer.parseInt(target.substring(11, 13)) * 60 + Integer.parseInt(target.substring(14, 16));
        s.onDrop.run(visit.id(), "p" + natalia, minute + 4);
        assertEquals("snapped to the grid", target, cardOf(s, visit.id()).start);
        assertNull(s.notice.get());

        // dropped before the store opens: refused, the card stays
        s.onDrop.run(visit.id(), "p" + natalia, 7 * 60);
        assertNotNull(s.notice.get());
        assertEquals(target, cardOf(s, visit.id()).start);
        s.onDismissNotice.run();
        assertNull(s.notice.get());

        s.onAdvance.run(visit.id(), VisitStatus.CONFIRMED);
        assertEquals(VisitStatus.CONFIRMED, cardOf(s, visit.id()).status);
        s.onAdvance.run(visit.id(), VisitStatus.IN_PROGRESS);
        assertFalse("started: it no longer moves", cardOf(s, visit.id()).movable);
    }

    @Test
    public void aNewBooking_stepByStep_andTheVisitsDialog() {
        signIn("bruno");
        var day = openDay().plusDays(1);
        this.app.flip("schedule?ag-date=" + day);
        schedule().onNew.run();
        var wizard = wizard();
        assertNotNull(wizard);
        assertEquals(1, wizard.step.get()
                .intValue());
        assertEquals(day, wizard.date.get());

        // the customer, then a pet of theirs
        var picker = (CustomerPickerScope) wizard.customerPicker.get();
        picker.onSearch.run("Ma");
        var options = picker.options.get();
        assertFalse(options.isEmpty());
        for (var option : options) {
            picker.onPick.run(option.id);
            if (!wizard.pets.get()
                    .isEmpty()) {
                break;
            }
        }
        assertEquals(2, wizard.step.get()
                .intValue());
        assertFalse(wizard.customerName.get()
                .isEmpty());
        wizard.onPickPet.run(wizard.pets.get()
                .get(0).id);
        assertEquals(3, wizard.step.get()
                .intValue());

        // the services: one team only
        var consultation = wizard.serviceChoices.get()
                .stream()
                .filter(choice -> choice.category == ServiceCategory.CONSULTATION)
                .findFirst()
                .orElseThrow();
        var bath = wizard.serviceChoices.get()
                .stream()
                .filter(choice -> choice.category == ServiceCategory.BATH)
                .findFirst()
                .orElseThrow();
        wizard.onToggleService.run(consultation.id);
        wizard.onToggleService.run(bath.id);
        assertEquals(List.of(Profile.VETERINARIAN, Profile.GROOMER), wizard.mixedTeams.get());
        assertEquals(3, wizard.reachable.get()
                .intValue());
        wizard.onToggleService.run(bath.id);
        assertEquals(4, wizard.reachable.get()
                .intValue());

        // a free time
        wizard.onStep.run(4);
        assertFalse(wizard.slotGroups.get()
                .isEmpty());
        var group = wizard.slotGroups.get()
                .get(0);
        wizard.fromTime.input("1000");
        assertTrue(wizard.slotGroups.get()
                .stream()
                .flatMap(each -> each.starts.stream())
                .allMatch(start -> start.substring(11).compareTo("10:00") >= 0));
        wizard.fromTime.input("");
        var start = group.starts.get(0);
        wizard.onPickSlot.run(group.professionalId, start);
        assertEquals(5, wizard.step.get()
                .intValue());
        assertTrue(address(), address().contains("an-start=" + start.replace(":", "%3A")));
        assertTrue(address().contains("an-services=" + consultation.id));

        wizard.notes.input("Primeira vez");
        wizard.onConfirm.run();
        assertNull("booked: the dialog closes", this.app.getRootScope().modal.get());
        assertEquals("schedule?ag-date=" + start.substring(0, 10), address());
        var s = schedule();
        var card = s.columns.get()
                .stream()
                .flatMap(column -> column.cards.stream())
                .filter(each -> each.start.equals(start) && "Primeira vez".equals(each.notes))
                .findFirst()
                .orElseThrow();

        // the visit's dialog
        s.onOpen.run(card.id);
        var dialog = visitDialog();
        assertEquals(card.id, dialog.visit.get());
        assertEquals(VisitStatus.SCHEDULED, dialog.status.get());
        assertEquals(1, dialog.timeline.get()
                .size());
        assertTrue(address().startsWith("schedule-visit?"));
        dialog.onAdvance.run(VisitStatus.CONFIRMED);
        assertEquals(VisitStatus.CONFIRMED, dialog.status.get());
        assertEquals("the most recent first", VisitStatus.CONFIRMED, dialog.timeline.get()
                .get(0).status);
        dialog.notesDraft.input("Trazer a carteira");
        dialog.onSaveNotes.run();
        assertEquals("Trazer a carteira", dialog.notes.get());
        dialog.onClose.run();
        assertNull(this.app.getRootScope().modal.get());
        assertEquals(VisitStatus.CONFIRMED, cardOf(schedule(), card.id).status);
    }

    @Test
    public void aGroomer_seesTheirOwnSchedule_andDoesNotBook() {
        signIn("sandra");
        this.app.flip("schedule");
        var s = schedule();
        assertFalse(s.canCreate.get());
        assertFalse(s.canFilterProfessional.get());
        assertEquals(1, s.columns.get()
                .size());
        assertEquals("Sandra Batista", s.columns.get()
                .get(0).title);
        this.app.flip("schedule-new");
        assertNull("no wizard", this.app.getRootScope().modal.get());
        assertSame(ScheduleKeys.PLACE, this.app.lastPlace());
    }

    // :: Helpers

    private void signIn(String login) {
        this.app.host.startAt("");
        var signIn = (SignInScope) this.app.content();
        signIn.onSignIn.run(login, "petshop");
        assertEquals("signed in: " + signIn.error.message(), 0, signIn.error.code());
    }

    private String address() {
        return this.app.host.history()
                .current();
    }

    private ScheduleScope schedule() {
        return (ScheduleScope) ((RestrictedScope) this.app.content()).content.get();
    }

    private ScheduleNewScope wizard() {
        return (ScheduleNewScope) this.app.getRootScope().modal.get();
    }

    private ScheduleVisitScope visitDialog() {
        return (ScheduleVisitScope) this.app.getRootScope().modal.get();
    }

    private static Card cardOf(ScheduleScope s, Long visitId) {
        return s.columns.get()
                .stream()
                .flatMap(column -> column.cards.stream())
                .filter(card -> card.id.equals(visitId))
                .findFirst()
                .orElseThrow();
    }

    /** The first weekday from two weeks ahead the unit is open on. */
    private LocalDate openDay() {
        var from = LocalDate.now()
                .plusDays(14);
        return this.app.actions()
                .run(new OpeningHoursQuery()
                        .withUnitId(UNIT)
                        .withFrom(from.toString())
                        .withTo(from.plusDays(13)
                                .toString()))
                .days()
                .stream()
                .filter(day -> day.opensAt() != null && LocalDate.parse(day.day())
                        .getDayOfWeek()
                        .getValue() <= 4)
                .map(day -> LocalDate.parse(day.day()))
                .findFirst()
                .orElseThrow();
    }

    private long userId(String login) {
        return this.app.actions()
                .run(new UserQuery())
                .users()
                .stream()
                .filter(user -> login.equals(user.login()))
                .findFirst()
                .orElseThrow()
                .id();
    }

    private long pet() {
        return this.app.actions()
                .run(new PetQuery().withSize(1))
                .page()
                .items()
                .get(0)
                .id();
    }
}
