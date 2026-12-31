package br.com.wdc.petshop.presentation.presenter.restricted.schedule.newvisit;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.EventOf2;
import br.com.wdc.framework.cube.FieldProp;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.api.service.ServiceStructs.ServiceCategory;
import br.com.wdc.petshop.api.user.UserStructs.Profile;
import br.com.wdc.petshop.i18n.Message;
import br.com.wdc.petshop.presentation.presenter.restricted.structs.PetCard;

/**
 * A new booking ({@link ScheduleNewPresenter}): the wizard in five steps, the customer (the picker), the pet, the
 * services, a free time and the confirmation. The view words the dates, the sizes, the prices and the teams.
 */
public class ScheduleNewScope extends Scope {

    public static final String CLASS_ID = "851b7f6fdd42";

    /** From 1 to 5, and the furthest step what is chosen reaches. */
    public final Prop<Integer> step = prop("step", 1);

    public final Prop<Integer> reachable = prop("reachable", 1);

    /** The customer's picker. */
    public final Prop<Scope> customerPicker = prop("customerPicker");

    public final Prop<Long> customer = prop("customer");

    /** The customer's name and first phone, once they come (the summary). */
    public final Prop<String> customerName = prop("customerName", "");

    public final Prop<String> customerPhone = prop("customerPhone", "");

    public final Prop<List<PetCard>> pets = prop("pets", List.of());

    public final Prop<Boolean> loadingPets = prop("loadingPets", false);

    public final Prop<Long> pet = prop("pet");

    public final Prop<List<ServiceChoice>> serviceChoices = prop("serviceChoices", List.of());

    public final Prop<List<Long>> services = prop("services", List.of());

    /** The teams of the services chosen, when more than one: they do not fit one booking. */
    public final Prop<List<Profile>> mixedTeams = prop("mixedTeams", List.of());

    /** The day of the times, and today (the earliest). */
    public final Prop<LocalDate> date = prop("date");

    public final Prop<LocalDate> today = prop("today");

    public final Prop<List<ProfessionalChoice>> professionalChoices = prop("professionalChoices", List.of());

    /** The professional the times are filtered by; {@code null}: every one. */
    public final Prop<Long> professionalFilter = prop("professionalFilter");

    /** From when, as typed: HH:MM, or empty. */
    public final FieldProp<String> fromTime = liveField(7, FormParam.asString("fromTime"), "");

    public final Prop<List<SlotGroup>> slotGroups = prop("slotGroups", List.of());

    public final Prop<Boolean> slotsLoading = prop("slotsLoading", false);

    /** Under the times: none free, none with the filters, a day past, or why they did not come. */
    public final Prop<Message> slotsNote = prop("slotsNote");

    /** The time chosen, its end (a free slot's, as the actions' contract writes them) and its professional. */
    public final Prop<String> start = prop("start");

    public final Prop<String> end = prop("end");

    public final Prop<Long> professional = prop("professional");

    public final Prop<String> professionalName = prop("professionalName", "");

    /** The notes, as typed (a draft). */
    public final FieldProp<String> notes = field(FormParam.asString("notes"), "");

    public final Prop<Boolean> saving = prop("saving", false);

    /** Why it did not book (kept: a failed navigation keeps it). */
    public final Prop<Message> error = keptProp("error", null);

    public final Event onClose = event(1);

    /** A step already reached. */
    public final EventOf<Integer> onStep = eventOf(2, FormParam.asInt("p.step"));

    public final EventOf<Long> onPickPet = eventOf(3, FormParam.asLong("p.petId"));

    /** A service in, or out. */
    public final EventOf<Long> onToggleService = eventOf(4, FormParam.asLong("p.serviceId"));

    /** The times' day; none for a text that is no day. */
    public final EventOf<LocalDate> onPickDate = eventOf(5, FormParam.asDate("p.date"));

    /** The professional the times are filtered by; none (or 0): every one. */
    public final EventOf<Long> onPickProfessional = eventOf(6, FormParam.asLong("p.professionalId"));

    public final EventOf2<Long, String> onPickSlot = eventOf2(8, FormParam.asLong("p.professionalId"),
            FormParam.asString(
                    "p.start"));

    public final Event onConfirm = event(10);

    /** A service offered, with its price for the pet's size */
    public static final class ServiceChoice {

        public Long id;

        public String name;

        public ServiceCategory category;

        public Integer minutes;

        /** In cents */
        public Integer price;

        public ServiceChoice() {
        }

        public ServiceChoice(Long id, String name, ServiceCategory category, Integer minutes, Integer price) {
            this.id = id;
            this.name = name;
            this.category = category;
            this.minutes = minutes;
            this.price = price;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof ServiceChoice that && Objects.equals(this.id,
                    that.id) && Objects.equals(this.name, that.name)
                    && Objects.equals(this.category,
                            that.category)
                    && Objects.equals(this.minutes, that.minutes) && Objects.equals(this.price,
                            that.price);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.id, this.name, this.category, this.minutes, this.price);
        }
    }

    /** A professional's free times */
    public static final class SlotGroup {

        public Long professionalId;

        public String professionalName;

        /** YYYY-MM-DDTHH:MM */
        public List<String> starts;

        public SlotGroup() {
        }

        public SlotGroup(Long professionalId, String professionalName, List<String> starts) {
            this.professionalId = professionalId;
            this.professionalName = professionalName;
            this.starts = starts;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof SlotGroup that && Objects.equals(this.professionalId,
                    that.professionalId)
                    && Objects.equals(this.professionalName,
                            that.professionalName)
                    && Objects.equals(this.starts, that.starts);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.professionalId, this.professionalName, this.starts);
        }
    }

    /** Who has free times */
    public static final class ProfessionalChoice {

        public Long id;

        public String name;

        public ProfessionalChoice() {
        }

        public ProfessionalChoice(Long id, String name) {
            this.id = id;
            this.name = name;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof ProfessionalChoice that && Objects.equals(this.id,
                    that.id) && Objects.equals(this.name, that.name);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.id, this.name);
        }
    }
}
