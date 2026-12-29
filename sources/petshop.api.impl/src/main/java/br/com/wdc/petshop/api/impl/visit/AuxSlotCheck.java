package br.com.wdc.petshop.api.impl.visit;

import static br.com.wdc.framework.domain.projection.ProjectionValues.PV;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.visit.VisitStructs;
import br.com.wdc.petshop.domain.security.Profile;
import br.com.wdc.petshop.domain.service.Service;
import br.com.wdc.petshop.domain.service.ServiceCategory;
import br.com.wdc.petshop.domain.unit.Unit;
import br.com.wdc.petshop.domain.user.User;
import br.com.wdc.petshop.domain.visit.Visit;
import br.com.wdc.petshop.domain.visit.VisitCriteria;
import br.com.wdc.petshop.domain.visit.VisitRepository;
import br.com.wdc.petshop.domain.visit.VisitService;
import br.com.wdc.petshop.domain.visit.VisitStatus;

/**
 * The schedule's rule, in the request's ambient: a unit's hours on a day, where a professional works on it, who
 * provides a service, a professional's busy times, and the check of a time for some services with a professional.
 * Shared on purpose: the dashboard reads today's hours and roster by it.
 */
public final class AuxSlotCheck {

    /** The refusals' parameter naming the professional. */
    private static final String PROFESSIONAL = "professional";

    private final VisitRepository visits;

    private final AuxVisitLookup lookup;

    public AuxSlotCheck(Repos repos) {
        this.visits = repos.visits();
        this.lookup = new AuxVisitLookup(repos);
    }

    /** A day's hours: when the unit opens and closes, in minutes from midnight. */
    public record OpenHours(int opens, int closes) {
    }

    /** The unit's hours on the day; {@code null} when it is closed (a holiday, or its weekday). */
    public static OpenHours openHours(Unit unit, LocalDate date) {
        if (unit == null || unit.holidays() != null && unit.holidays()
                .stream()
                .anyMatch(holiday -> date.equals(holiday.day()))) {
            return null;
        }
        var weekday = date.getDayOfWeek() == DayOfWeek.SUNDAY ? 0
                : date.getDayOfWeek()
                        .getValue();
        if (unit.hours() == null) {
            return null;
        }
        return unit.hours()
                .stream()
                .filter(hours -> hours.weekday() == weekday)
                .findFirst()
                .map(hours -> new OpenHours(hours.opensAt()
                        .toSecondOfDay() / 60,
                        hours.closesAt()
                                .toSecondOfDay() / 60))
                .orElse(null);
    }

    /** The units a professional works at, by key. */
    static List<Long> unitsOf(User user) {
        return user.units() == null ? List.of()
                : user.units()
                        .stream()
                        .map(Unit::id)
                        .sorted()
                        .toList();
    }

    /** The unit a professional works at on a day: those with two alternate. */
    public static long workUnitOf(User user, LocalDate date) {
        var units = unitsOf(user);
        return units.get(Math.floorMod(date.toEpochDay(), units.size()));
    }

    /** The team that handles the services provides them; a manager, the reception's too. */
    static boolean provides(User professional, Profile team) {
        return professional.profile() == team || team == Profile.RECEPTIONIST
                && professional.profile() == Profile.MANAGER;
    }

    /** A visit that takes a professional's time: its interval, and whether it blocks it (boarding does not). */
    record Busy(long id, LocalDateTime start, LocalDateTime end, boolean blocks) {
    }

    /** The professional's visits not cancelled that start around the day: those a time on it may overlap. */
    List<Busy> busyOf(long professionalId, LocalDate date) {
        return this.visits.fetch(new VisitCriteria()
                .withProfessionalId(professionalId)
                .withStatus(status -> status.ne(VisitStatus.CANCELLED))
                .withStart(start -> start.ge(date.minusDays(1)
                        .atStartOfDay()))
                .withStart(start -> start.lt(date.plusDays(2)
                        .atStartOfDay()))
                .withProjection(busyProjection()))
                .stream()
                .map(visit -> {
                    var services = AuxVisitRows.servicesOf(visit);
                    return new Busy(visit.id(), visit.start(), visit.end(), services.isEmpty() || services.get(0)
                            .category() != ServiceCategory.BOARDING);
                })
                .toList();
    }

    /** A visit that takes the professional's time: when, and its services' kinds. */
    private static Visit busyProjection() {
        return new Visit()
                .withId(PV.i64)
                .withStart(LocalDateTime.MIN)
                .withEnd(LocalDateTime.MIN)
                .withServices(PV.singletonList(new VisitService().withService(new Service()
                        .withId(PV.i64)
                        .withCategory(ServiceCategory.BATH)), null));
    }

    /** A visit of the list that overlaps the interval, besides {@code ignoreId}; {@code null} for none. */
    static Busy overlapping(List<Busy> busy, LocalDateTime start, LocalDateTime end, Long ignoreId) {
        return busy.stream()
                .filter(visit -> visit.blocks() && !Objects.equals(visit.id(), ignoreId) && visit.start()
                        .isBefore(end)
                        && visit.end()
                                .isAfter(start))
                .min(Comparator.comparing(Busy::start))
                .orElse(null);
    }

    /**
     * Checks a time for the services with the professional: their team, the unit's roster on the day, its hours and the
     * professional's other visits (the reception has no conflicts); answers when it ends.
     */
    LocalDateTime checkSlot(long unitId, List<Service> services, User professional, LocalDateTime start,
            Long ignoreId) {
        var team = services.get(0)
                .category()
                .handledBy();
        if (!provides(professional, team)) {
            throw new ApiException(VisitStructs.Error.NOT_PROVIDED, Map.of(PROFESSIONAL, professional.name(),
                    "service", services.get(0)
                            .name()
                            .toLowerCase(java.util.Locale.ROOT)));
        }
        var date = start.toLocalDate();
        var units = unitsOf(professional);
        if (!units.contains(unitId) || units.size() > 1 && workUnitOf(professional, date) != unitId) {
            throw new ApiException(VisitStructs.Error.NOT_WORKING, Map.of(PROFESSIONAL, professional.name(), "date",
                    date.toString()));
        }
        var hours = openHours(this.lookup.unit(unitId), date);
        if (hours == null) {
            throw new ApiException(VisitStructs.Error.CLOSED);
        }
        var minutes = services.stream()
                .mapToInt(Service::minutes)
                .sum();
        var opens = date.atStartOfDay()
                .plusMinutes(hours.opens());
        var closes = date.atStartOfDay()
                .plusMinutes(hours.closes());
        var end = start.plusMinutes(minutes);
        if (team == Profile.RECEPTIONIST && end.isAfter(closes)) {
            end = closes;
        }
        if (start.isBefore(opens) || end.isAfter(closes)) {
            throw new ApiException(VisitStructs.Error.OUTSIDE_HOURS);
        }
        if (team != Profile.RECEPTIONIST) {
            var other = overlapping(busyOf(professional.id(), date), start, end, ignoreId);
            if (other != null) {
                throw new ApiException(VisitStructs.Error.OVERLAP, Map.of(PROFESSIONAL, professional.name(), "start",
                        AuxVisitRows.TIME.format(other.start()), "end", AuxVisitRows.TIME.format(other.end())));
            }
        }
        return end;
    }
}
