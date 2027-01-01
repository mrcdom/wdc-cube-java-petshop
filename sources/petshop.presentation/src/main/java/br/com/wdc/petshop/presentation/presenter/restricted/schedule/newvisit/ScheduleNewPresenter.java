package br.com.wdc.petshop.presentation.presenter.restricted.schedule.newvisit;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.cube.AbstractCubePresenter;
import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.Delivery;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.ScopeSlot;
import br.com.wdc.petshop.api.customer.CustomerGet;
import br.com.wdc.petshop.api.customer.CustomerStructs.CustomerRow;
import br.com.wdc.petshop.api.pet.PetQuery;
import br.com.wdc.petshop.api.pet.PetStructs.PetRow;
import br.com.wdc.petshop.api.service.ServiceCategoryQuery;
import br.com.wdc.petshop.api.service.ServiceQuery;
import br.com.wdc.petshop.api.service.ServiceStructs.CategoryRow;
import br.com.wdc.petshop.api.service.ServiceStructs.ServiceCategory;
import br.com.wdc.petshop.api.service.ServiceStructs.ServiceRow;
import br.com.wdc.petshop.api.service.ServiceStructs.SizePrice;
import br.com.wdc.petshop.api.user.UserStructs.Profile;
import br.com.wdc.petshop.api.visit.FreeSlotQuery;
import br.com.wdc.petshop.api.visit.FreeSlotQuery.FreeSlot;
import br.com.wdc.petshop.api.visit.VisitCreate;
import br.com.wdc.petshop.api.visit.VisitStructs;
import br.com.wdc.petshop.api.visit.VisitStructs.NewVisit;
import br.com.wdc.petshop.i18n.Message;
import br.com.wdc.petshop.i18n.Messages;
import br.com.wdc.petshop.presentation.ApiErrorMessages;
import br.com.wdc.petshop.presentation.IsoTimes;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.component.customerpicker.CustomerPickerPresenter;
import br.com.wdc.petshop.presentation.component.customerpicker.CustomerPickerScope.CustomerOption;
import br.com.wdc.petshop.presentation.presenter.restricted.schedule.ScheduleKeys;
import br.com.wdc.petshop.presentation.presenter.restricted.schedule.SchedulePresenter;
import br.com.wdc.petshop.presentation.presenter.restricted.schedule.newvisit.ScheduleNewScope.ProfessionalChoice;
import br.com.wdc.petshop.presentation.presenter.restricted.schedule.newvisit.ScheduleNewScope.ServiceChoice;
import br.com.wdc.petshop.presentation.presenter.restricted.schedule.newvisit.ScheduleNewScope.SlotGroup;
import br.com.wdc.petshop.presentation.presenter.restricted.structs.PetCard;

/**
 * A new booking, in a dialog over the schedule: the wizard customer, pet, services, free time, confirmation. What is
 * chosen and the step go to the address (the draft survives a reload; the notes do not), and what each step needs comes
 * when it is reached: the services once, the customer's pets on a pick, the free times for the services on the day.
 * Booked, it tells the schedule and goes back to it on the day booked; a time taken meanwhile goes back to the times,
 * read again.
 */
public class ScheduleNewPresenter extends AbstractCubePresenter<PetshopApplication, ScheduleNewScope> {

    /** The most pets a customer's list brings. */
    static final int MOST_PETS = 100;

    /** The modal layer, from the level above on each trip: the release takes the dialog away. */
    private ScopeSlot modalSlot;

    private SchedulePresenter owner;

    public final CustomerPickerPresenter customerPicker;

    /** The services and their categories, once they come. */
    private List<ServiceRow> services;

    private Map<ServiceCategory, Profile> teams = Map.of();

    private final Prop<Boolean> catalogAsked = state("catalogAsked", false);

    /** The customer whose pets are at hand (or on their way). */
    private final Prop<Long> petsFor = state("petsFor");

    /** The free times at hand, and what they are for: unit|day|services. */
    private List<FreeSlot> slots = List.of();

    private final Prop<String> slotsFor = state("slotsFor");

    private record Catalog(List<ServiceRow> services, List<CategoryRow> categories) {
    }

    private record Pets(Long customerId, CustomerRow customer, List<PetRow> pets) {
    }

    private record Slots(String signature, List<FreeSlot> slots) {
    }

    private final Delivery<Catalog> catalogLoad = this.<Catalog>delivery(this::catalogLoaded, this::catalogFailed);

    private final Delivery<Pets> petsLoad = this.<Pets>delivery(this::petsLoaded, this::petsFailed);

    private final Delivery<Slots> slotsLoad = this.<Slots>delivery(this::slotsLoaded, this::slotsFailed);

    public ScheduleNewPresenter(PetshopApplication app) {
        super(app, new ScheduleNewScope());
        this.customerPicker = new CustomerPickerPresenter(this, new CustomerPickerPresenter.Handlers(
                this::onPickCustomer, this::onClearCustomer, () -> null));
        var s = this.scope;
        s.customerPicker.set(this.customerPicker.scope);
        s.onClose.bind(this::onClose);
        s.onStep.bind(this::onStep);
        s.onPickPet.bind(this::onPickPet);
        s.onToggleService.bind(this::onToggleService);
        s.onPickDate.bind(this::onPickDate);
        s.onPickProfessional.bind(this::onPickProfessional);
        s.fromTime.onInput(this::onFromTime);
        s.onPickSlot.bind(this::onPickSlot);
        s.onConfirm.bind(this::onConfirm);
    }

    @Override
    public boolean applyParameters(CubeIntent intent, boolean initialization, boolean deepest) {
        var keys = new ScheduleNewKeys(this.app, intent);
        var profile = this.app.getProfile();
        if (profile == null || !VisitStructs.BOOKERS.contains(profile.profile())) {
            // a profile that does not book: the schedule, with what the address brought of it
            this.app.flip(ScheduleKeys.PLACE, intent);
            return false;
        }
        this.owner = keys.owner();
        var s = this.scope;
        var today = this.app.today();
        s.today.set(today);
        var customer = keys.customer();
        if (!Objects.equals(customer, s.customer.get())) {
            s.customerName.set("");
            s.customerPhone.set("");
            s.pets.set(List.of());
            this.customerPicker.show(customer == null ? null : new CustomerOption(customer, "", "", ""));
        }
        s.customer.set(customer);
        s.pet.set(customer != null ? keys.pet() : null);
        s.services.set(keys.services());
        var asked = keys.start();
        var start = asked == null || asked.toLocalDate()
                .isBefore(today) ? null : asked;
        s.start.set(IsoTimes.contractMoment(start));
        s.professional.set(start != null ? keys.slotProfessional() : null);
        var chosen = slotOf(s.start.get(), s.professional.get());
        s.professionalName.set(chosen == null ? "" : chosen.professionalName());
        s.end.set(chosen == null ? null : chosen.end());
        var date = start != null ? start.toLocalDate()
                : Objects.requireNonNullElseGet(keys.slotDate(), this::defaultDate);
        s.date.set(date.isBefore(today) ? today : date);
        writeServices();
        writeReach(keys.step());
        this.modalSlot = keys.modalSlot();
        this.modalSlot.setScope(s);
        ensureLoaded();
        return true;
    }

    @Override
    public void publishParameters(CubeIntent intent) {
        var s = this.scope;
        new ScheduleNewKeys(this.app, intent).withStep(s.step.get())
                .withCustomer(s.customer.get())
                .withPet(s.pet.get())
                .withServices(s.services.get())
                .withStart(IsoTimes.moment(s.start.get()))
                .withSlotProfessional(s.professional.get())
                // the times' day goes only when it is neither the time chosen's nor the schedule's
                .withSlotDate(s.start.get() == null && !s.date.get()
                        .equals(defaultDate()) ? s.date.get() : null);
    }

    /** Only while the layer still shows this dialog: from one dialog to another, the next one holds it already. */
    @Override
    public void release() {
        if (this.modalSlot != null && this.app.getRootScope().modal.get() == this.scope) {
            this.modalSlot.setScope(null);
        }
        super.release();
    }

    /** The day the schedule shows, or today. */
    private LocalDate defaultDate() {
        var today = this.app.today();
        var shown = this.owner == null ? today : this.owner.shownDate();
        return shown.isBefore(today) ? today : shown;
    }

    // :: Events

    /** Back to the schedule as it is: nothing changed, nobody told. */
    private void onClose() {
        new ScheduleKeys(this.app).flipReplacing();
    }

    private void onStep(Integer step) {
        var s = this.scope;
        if (step != null && step >= 1 && step <= s.reachable.get() && step != s.step.get()
                .intValue()) {
            s.step.set(step);
            ensureLoaded();
        }
    }

    private void onPickCustomer(Long customerId) {
        var s = this.scope;
        if (customerId == null) {
            return;
        }
        if (!customerId.equals(s.customer.get())) {
            s.customer.set(customerId);
            s.customerName.set("");
            s.customerPhone.set("");
            s.pets.set(List.of());
            s.pet.set(null);
            noSlot();
        }
        writeReach(2);
        ensureLoaded();
    }

    private void onClearCustomer() {
        var s = this.scope;
        s.customer.set(null);
        s.customerName.set("");
        s.customerPhone.set("");
        s.pets.set(List.of());
        s.pet.set(null);
        this.petsFor.set(null);
        noSlot();
        writeReach(1);
    }

    private void onPickPet(Long petId) {
        var s = this.scope;
        if (s.pets.get()
                .stream()
                .noneMatch(pet -> pet.id.equals(petId))) {
            return;
        }
        s.pet.set(petId);
        writeServices();
        writeReach(3);
        ensureLoaded();
    }

    private void onToggleService(Long serviceId) {
        var s = this.scope;
        if (s.serviceChoices.get()
                .stream()
                .noneMatch(choice -> choice.id.equals(serviceId))) {
            return;
        }
        var chosen = new ArrayList<>(s.services.get());
        if (!chosen.remove(serviceId)) {
            chosen.add(serviceId);
        }
        s.services.set(List.copyOf(chosen));
        noSlot();
        // the "one team" rule applies at once: the notice locks (or frees) the next step
        writeServices();
        writeReach(s.step.get());
        ensureLoaded();
    }

    private void onPickDate(LocalDate date) {
        var s = this.scope;
        if (date == null || date.equals(s.date.get())) {
            return;
        }
        if (date.isBefore(this.app.today())) {
            s.slotsNote.set(Messages.scheduleNewPickFuture());
            return;
        }
        s.date.set(date);
        noSlot();
        writeReach(s.step.get());
        ensureLoaded();
    }

    private void onPickProfessional(Long professionalId) {
        this.scope.professionalFilter.set(professionalId != null && professionalId > 0 ? professionalId : null);
        writeSlots();
    }

    /** Another time to look from: the free slots from it. */
    private void onFromTime(String typed) {
        writeSlots();
    }

    private void onPickSlot(Long professionalId, String start) {
        var slot = slotOf(start, professionalId);
        if (slot == null) {
            return;
        }
        var s = this.scope;
        s.start.set(slot.start());
        s.end.set(slot.end());
        s.professional.set(slot.professionalId());
        s.professionalName.set(slot.professionalName());
        s.error.set(null);
        writeReach(5);
    }

    /** Books; a time taken meanwhile goes back to the times, read again. */
    private void onConfirm() {
        var s = this.scope;
        var unitId = this.owner == null ? null : this.owner.unitId();
        var notes = s.notes.get()
                .strip();
        if (s.reachable.get() < 5 || Boolean.TRUE.equals(s.saving.get()) || unitId == null
                || notes.length() > VisitStructs.NOTES_MAX) {
            return;
        }
        s.error.set(null);
        var start = s.start.get();
        try {
            this.app.actions()
                    .run(new VisitCreate().withVisit(new NewVisit(unitId, s.pet.get(), s.services.get(), s.professional
                            .get(), start, notes)));
        } catch (ApiException refused) {
            if (!ApiErrorMessages.isTheRequests(refused)) {
                throw refused;
            }
            s.error.set(ApiErrorMessages.of(refused));
            if (refused.error()
                    .status() == 409) {
                noSlot();
                this.slotsFor.set(null);
                writeReach(4);
                ensureLoaded();
            }
            return;
        }
        // whoever changed the data tells the list's owner, and the schedule shows the day booked
        if (this.owner != null) {
            this.owner.showDay(IsoTimes.moment(start)
                    .toLocalDate());
            this.owner.refresh();
        }
        new ScheduleKeys(this.app).flipReplacing();
    }

    // :: What is chosen

    /** The free slot of a start (compared as moments) and a professional; {@code null} for none. */
    private FreeSlot slotOf(String start, Long professionalId) {
        var moment = IsoTimes.moment(start);
        return moment == null ? null
                : this.slots.stream()
                        .filter(slot -> moment.equals(IsoTimes.moment(slot.start())) && Objects.equals(slot
                                .professionalId(), professionalId))
                        .findFirst()
                        .orElse(null);
    }

    private void noSlot() {
        var s = this.scope;
        s.start.set(null);
        s.end.set(null);
        s.professional.set(null);
        s.professionalName.set("");
    }

    /** How far what is chosen reaches, and the step asked for, not past it. */
    private void writeReach(int step) {
        var s = this.scope;
        var reachable = 1;
        if (s.customer.get() != null) {
            reachable = 2;
        }
        if (reachable == 2 && s.pet.get() != null) {
            reachable = 3;
        }
        if (reachable == 3 && !s.services.get()
                .isEmpty() && s.mixedTeams.get()
                        .isEmpty()) {
            reachable = 4;
        }
        if (reachable == 4 && s.start.get() != null && s.professional.get() != null) {
            reachable = 5;
        }
        s.reachable.set(reachable);
        // with no step reachable yet, the first: the lower bound wins, which Math.clamp refuses
        s.step.set(Math.max(1, Math.min(step, Math.min(reachable, ScheduleNewKeys.STEPS)))); // NOSONAR java:S6885
    }

    /** The services offered with their price for the pet's size; those chosen, known; their teams. */
    private void writeServices() {
        if (this.services == null) {
            return;
        }
        var s = this.scope;
        var pet = s.pets.get()
                .stream()
                .filter(each -> each.id.equals(s.pet.get()))
                .findFirst()
                .orElse(null);
        var size = pet == null || pet.size == null ? "M" : pet.size;
        s.serviceChoices.set(this.services.stream()
                .map(service -> new ServiceChoice(service.id(), service.name(), service.category(), service
                        .minutes(),
                        service.prices()
                                .stream()
                                .filter(price -> size.equals(price.size()))
                                .map(SizePrice::cents)
                                .findFirst()
                                .orElse(0)))
                .toList());
        var known = this.services.stream()
                .map(ServiceRow::id)
                .toList();
        var chosen = s.services.get()
                .stream()
                .filter(known::contains)
                .toList();
        if (chosen.size() != s.services.get()
                .size()) {
            s.services.set(chosen);
        }
        var chosenTeams = new LinkedHashSet<Profile>();
        for (var id : chosen) {
            this.services.stream()
                    .filter(service -> service.id()
                            .equals(id))
                    .findFirst()
                    .map(service -> this.teams.get(service.category()))
                    .ifPresent(chosenTeams::add);
        }
        s.mixedTeams.set(chosenTeams.size() > 1 ? List.copyOf(chosenTeams) : List.of());
    }

    /** Who has free times, the filter kept while they still have. */
    private void writeProfessionals() {
        var s = this.scope;
        var people = new LinkedHashMap<Long, String>();
        this.slots.forEach(slot -> people.put(slot.professionalId(), slot.professionalName()));
        s.professionalChoices.set(people.entrySet()
                .stream()
                .map(each -> new ProfessionalChoice(each.getKey(), each.getValue()))
                .toList());
        if (!people.containsKey(s.professionalFilter.get())) {
            s.professionalFilter.set(null);
        }
    }

    /** The free times by professional, with the professional and the "from" filters; the notice under them. */
    private void writeSlots() {
        var s = this.scope;
        var who = s.professionalFilter.get();
        var from = minutesOf(s.fromTime.get());
        var groups = new LinkedHashMap<Long, SlotGroup>();
        for (var slot : this.slots) {
            if (!shown(slot, who, from)) {
                continue;
            }
            groups.computeIfAbsent(slot.professionalId(), id -> new SlotGroup(id, slot.professionalName(),
                    new ArrayList<>())).starts.add(slot.start());
        }
        s.slotGroups.set(groups.values()
                .stream()
                .map(group -> new SlotGroup(group.professionalId, group.professionalName, List.copyOf(group.starts)))
                .toList());
        if (!Boolean.TRUE.equals(s.slotsLoading.get())) {
            s.slotsNote.set(slotsNoteOf(this.slots.isEmpty(), groups.isEmpty()));
        }
    }

    /** A time typed ({@link IsoTimes#typedTime}) in minutes; {@code null} when it is no time. */
    static Integer minutesOf(String text) {
        var time = IsoTimes.typedTime(text);
        return time == null ? null : IsoTimes.minuteOf(time);
    }

    // :: Loading

    /** What the step reached needs and is not at hand: the services, the customer's pets, the free times. */
    private void ensureLoaded() {
        var s = this.scope;
        if (this.services == null && !Boolean.TRUE.equals(this.catalogAsked.get())) {
            this.catalogAsked.set(true);
            this.catalogLoad.start(() -> {
                var actions = this.app.actions();
                return new Catalog(actions.run(new ServiceQuery())
                        .services(),
                        actions.run(new ServiceCategoryQuery())
                                .categories());
            });
        }
        var customer = s.customer.get();
        if (customer != null && !customer.equals(this.petsFor.get())) {
            this.petsFor.set(customer);
            s.loadingPets.set(true);
            this.petsLoad.start(() -> petsOf(customer));
        }
        var unitId = this.owner == null ? null : this.owner.unitId();
        if (s.reachable.get() >= 4 && unitId != null) {
            var signature = unitId + "|" + s.date.get() + "|" + s.services.get();
            if (!signature.equals(this.slotsFor.get())) {
                this.slotsFor.set(signature);
                s.slotsLoading.set(true);
                s.slotsNote.set(null);
                var date = s.date.get();
                var chosenServices = s.services.get();
                this.slotsLoad.start(() -> new Slots(signature, this.app.actions()
                        .run(new FreeSlotQuery()
                                .withUnitId(unitId)
                                .withDate(date.toString())
                                .withServiceIds(chosenServices))
                        .slots()));
            }
        }
    }

    /** A customer and their pets; no pets when the customer is gone. */
    private Pets petsOf(long customer) {
        var actions = this.app.actions();
        CustomerRow info;
        try {
            info = actions.run(new CustomerGet().withCustomerId(customer))
                    .customer();
        } catch (ApiException refused) {
            if (!ApiErrorMessages.isTheRequests(refused)) {
                throw refused;
            }
            return new Pets(customer, null, List.of());
        }
        return new Pets(customer, info, actions.run(new PetQuery()
                .withCustomerId(customer)
                .withSize(MOST_PETS))
                .page()
                .items());
    }

    private void catalogLoaded(Catalog catalog) {
        this.services = catalog.services();
        var byCategory = new LinkedHashMap<ServiceCategory, Profile>();
        catalog.categories()
                .forEach(category -> byCategory.put(category.id(), category.handledBy()));
        this.teams = Map.copyOf(byCategory);
        writeServices();
        writeReach(this.scope.step.get());
        ensureLoaded();
    }

    private void catalogFailed(Exception caught) {
        this.catalogAsked.set(false);
        this.scope.error.set(caught instanceof ApiException refused ? ApiErrorMessages.of(refused)
                : Messages.scheduleLoadFailed());
    }

    /** The customer's pets: a customer gone starts over at the customer, a pet not theirs leaves. */
    private void petsLoaded(Pets loaded) {
        var s = this.scope;
        if (!loaded.customerId()
                .equals(s.customer.get())) {
            return;
        }
        s.loadingPets.set(false);
        var before = addressOf();
        var info = loaded.customer();
        if (info == null) {
            s.customer.set(null);
            s.pet.set(null);
            s.pets.set(List.of());
            this.petsFor.set(null);
            this.customerPicker.show(null);
        } else {
            var phone = info.phones() == null || info.phones()
                    .isEmpty() ? ""
                            : info.phones()
                                    .get(0);
            s.customerName.set(info.name());
            s.customerPhone.set(phone);
            this.customerPicker.show(new CustomerOption(info.id(), info.name(), info.cpf() == null ? "" : info.cpf(),
                    phone));
            var pictures = this.app.pictures();
            s.pets.set(loaded.pets()
                    .stream()
                    .map(row -> PetCard.of(row, pictures))
                    .toList());
            if (s.pet.get() != null && loaded.pets()
                    .stream()
                    .noneMatch(pet -> pet.id()
                            .equals(s.pet.get()))) {
                s.pet.set(null);
            }
        }
        writeServices();
        writeReach(s.step.get());
        // what the address brought and no longer holds leaves it, in place
        if (!before.equals(addressOf())) {
            this.app.replaceHistoryEntry();
        }
        ensureLoaded();
    }

    private void petsFailed(Exception caught) {
        this.petsFor.set(null);
        this.scope.loadingPets.set(false);
        this.scope.error.set(caught instanceof ApiException refused ? ApiErrorMessages.of(refused)
                : Messages.scheduleLoadFailed());
    }

    /** The free times: a time chosen that is no longer free leaves. */
    private void slotsLoaded(Slots loaded) {
        var s = this.scope;
        if (!loaded.signature()
                .equals(this.slotsFor.get())) {
            return;
        }
        this.slots = loaded.slots();
        s.slotsLoading.set(false);
        var before = addressOf();
        writeProfessionals();
        writeSlots();
        var chosen = slotOf(s.start.get(), s.professional.get());
        if (s.start.get() != null && chosen == null) {
            noSlot();
        } else if (chosen != null) {
            s.professionalName.set(chosen.professionalName());
            s.end.set(chosen.end());
        }
        writeReach(s.step.get());
        if (!before.equals(addressOf())) {
            this.app.replaceHistoryEntry();
        }
    }

    private void slotsFailed(Exception caught) {
        this.slotsFor.set(null);
        this.scope.slotsLoading.set(false);
        this.scope.slotsNote.set(caught instanceof ApiException refused ? ApiErrorMessages.of(refused)
                : Messages.scheduleNewSlotsFailed());
    }

    private String addressOf() {
        var s = this.scope;
        return s.step.get() + "|" + s.customer.get() + "|" + s.pet.get() + "|" + s.services.get() + "|" + s.start
                .get();
    }

    /** Under the times: none free, none with the filters, or nothing to say. */
    private static Message slotsNoteOf(boolean noneFree, boolean noneShown) {
        if (noneFree) {
            return Messages.scheduleNewNoSlots();
        }
        return noneShown ? Messages.scheduleNewNoSlotsFiltered() : null;
    }

    /** Whether the filters let a free time through: the professional chosen, from the time typed on. */
    private static boolean shown(FreeSlot slot, Long who, Integer from) {
        if (who != null && !who.equals(slot.professionalId())) {
            return false;
        }
        return from == null || IsoTimes.minuteOf(slot.start()) >= from;
    }
}
