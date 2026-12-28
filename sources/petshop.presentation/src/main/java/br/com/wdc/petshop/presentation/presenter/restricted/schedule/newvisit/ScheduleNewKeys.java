package br.com.wdc.petshop.presentation.presenter.restricted.schedule.newvisit;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.stream.Collectors;

import br.com.wdc.framework.cube.CubeIntent;
import br.com.wdc.framework.cube.CubePlace;
import br.com.wdc.petshop.presentation.PetshopApplication;
import br.com.wdc.petshop.presentation.presenter.restricted.schedule.ScheduleKeys;

/**
 * A new booking, in a dialog over the schedule: the wizard's step and what it chose so far (the customer, the pet,
 * the services, the time and its professional; the day of the times before one is chosen). The notes are a draft: they
 * stay out of the address.
 */
public class ScheduleNewKeys extends ScheduleKeys {

    public static final String PREFIX = "an";

    public static final CubePlace PLACE = ScheduleKeys.PLACE.child("schedule-new", ScheduleNewPresenter::new);

    /** The wizard's steps: customer, pet, services, time, confirmation. */
    public static final int STEPS = 5;

    private static final class P {
        static final String STEP = PREFIX + "-step";
        static final String CUSTOMER = PREFIX + "-customer";
        static final String PET = PREFIX + "-pet";
        static final String SERVICES = PREFIX + "-services";
        static final String START = PREFIX + "-start";
        static final String PROFESSIONAL = PREFIX + "-professional";
        static final String DATE = PREFIX + "-date";
    }

    public ScheduleNewKeys(PetshopApplication app) {
        this(app, null);
    }

    public ScheduleNewKeys(PetshopApplication app, CubeIntent intent) {
        super(app, intent, PLACE);
    }

    /** From 1 to {@link #STEPS}; the first, the default, stays out of the address. */
    public int step() {
        var step = intent().getParameterAsInteger(P.STEP, 1);
        return step == null || step < 1 || step > STEPS ? 1 : step;
    }

    public ScheduleNewKeys withStep(int step) {
        intent().setParameter(P.STEP, step > 1 && step <= STEPS ? Integer.valueOf(step) : null);
        return this;
    }

    public Long customer() {
        return idOf(intent().getParameterAsLong(P.CUSTOMER, null));
    }

    public ScheduleNewKeys withCustomer(Long customer) {
        intent().setParameter(P.CUSTOMER, idOf(customer));
        return this;
    }

    public Long pet() {
        return idOf(intent().getParameterAsLong(P.PET, null));
    }

    public ScheduleNewKeys withPet(Long pet) {
        intent().setParameter(P.PET, idOf(pet));
        return this;
    }

    /** The services' ids, in order, without repeats. */
    public List<Long> services() {
        var text = intent().getParameterAsString(P.SERVICES, null);
        var ids = new LinkedHashSet<Long>();
        if (text != null) {
            for (var part : text.split(",")) {
                try {
                    var id = Long.parseLong(part.trim());
                    if (id > 0) {
                        ids.add(id);
                    }
                } catch (NumberFormatException wrong) {
                    // not an id: left out
                }
            }
        }
        return List.copyOf(new ArrayList<>(ids));
    }

    public ScheduleNewKeys withServices(List<Long> services) {
        intent().setParameter(P.SERVICES, services == null || services.isEmpty() ? null
                : services.stream()
                        .map(String::valueOf)
                        .collect(Collectors.joining(",")));
        return this;
    }

    /** The time chosen, YYYY-MM-DDTHH:MM; {@code null}: none. */
    public String start() {
        var text = intent().getParameterAsString(P.START, null);
        if (text == null) {
            return null;
        }
        try {
            return LocalDateTime.parse(text)
                    .toString();
        } catch (DateTimeParseException wrong) {
            return null;
        }
    }

    public ScheduleNewKeys withStart(String start) {
        intent().setParameter(P.START, start);
        return this;
    }

    /** The professional of the time chosen. */
    public Long slotProfessional() {
        return idOf(intent().getParameterAsLong(P.PROFESSIONAL, null));
    }

    public ScheduleNewKeys withSlotProfessional(Long professional) {
        intent().setParameter(P.PROFESSIONAL, idOf(professional));
        return this;
    }

    /** The day of the times, before one is chosen; {@code null}: the schedule's. */
    public String slotDate() {
        return dayOf(intent().getParameterAsString(P.DATE, null));
    }

    public ScheduleNewKeys withSlotDate(String date) {
        intent().setParameter(P.DATE, dayOf(date));
        return this;
    }

    private static Long idOf(Long id) {
        return id != null && id > 0 ? id : null;
    }
}
