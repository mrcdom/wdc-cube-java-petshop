package br.com.wdc.petshop.api.impl.visit;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.domain.exception.InvalidRequestException;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.impl.UserUnits;
import br.com.wdc.petshop.api.visit.VisitStructs;
import br.com.wdc.petshop.api.visit.VisitStructs.VisitEventRow;
import br.com.wdc.petshop.api.visit.VisitStructs.VisitRow;
import br.com.wdc.petshop.domain.AnimalSize;
import br.com.wdc.petshop.domain.PetshopAmbient;
import br.com.wdc.petshop.domain.customer.Customer;
import br.com.wdc.petshop.domain.pet.Pet;
import br.com.wdc.petshop.domain.security.Profile;
import br.com.wdc.petshop.domain.service.Service;
import br.com.wdc.petshop.domain.service.ServiceCategory;
import br.com.wdc.petshop.domain.service.ServiceCriteria;
import br.com.wdc.petshop.domain.service.ServicePrice;
import br.com.wdc.petshop.domain.service.ServiceRepository;
import br.com.wdc.petshop.domain.species.Species;
import br.com.wdc.petshop.domain.unit.Unit;
import br.com.wdc.petshop.domain.unit.UnitCriteria;
import br.com.wdc.petshop.domain.unit.UnitHoliday;
import br.com.wdc.petshop.domain.unit.UnitHours;
import br.com.wdc.petshop.domain.unit.UnitRepository;
import br.com.wdc.petshop.domain.user.User;
import br.com.wdc.petshop.domain.user.UserRepository;
import br.com.wdc.petshop.domain.visit.Visit;
import br.com.wdc.petshop.domain.visit.VisitCriteria;
import br.com.wdc.petshop.domain.visit.VisitEvent;
import br.com.wdc.petshop.domain.visit.VisitRepository;
import br.com.wdc.petshop.domain.visit.VisitService;
import br.com.wdc.petshop.domain.visit.VisitStatus;

/**
 * The visit as the actions of the subject {@code visit} read and check it: its record and row, the unit asked for,
 * the services, and the rules of a time (the professional's team and roster, the unit's hours, the other visits), as
 * the TypeScript pet shop's {@code schedule_mapping}.
 */
public final class VisitRows {

    /** A visit's start and end, as the actions write them. */
    static final DateTimeFormatter MINUTE = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

    /** A time of day. */
    static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    /** The most visits a read brings in one block (the repositories' row cap). */
    private static final int BLOCK = 1000;

    private VisitRows() {
    }

    // :: Projections and rows

    /** The record's fields: what a change writes back. */
    static Visit recordProjection() {
        var pv = ProjectionValues.INSTANCE;
        return new Visit().withId(pv.i64)
                .withUnit(new Unit().withId(pv.i64))
                .withPet(new Pet().withId(pv.i64))
                .withServices(pv.singletonList(new VisitService().withService(new Service().withId(pv.i64)), null))
                .withProfessional(new User().withId(pv.i64))
                .withStart(LocalDateTime.MIN)
                .withEnd(LocalDateTime.MIN)
                .withStatus(VisitStatus.SCHEDULED)
                .withNotes(pv.str)
                .withEvents(pv.singletonList(new VisitEvent().withAt(LocalDateTime.MIN)
                        .withStatus(VisitStatus.SCHEDULED)
                        .withUser(new User().withId(pv.i64))
                        .withNote(pv.str), null));
    }

    /** The schedule's row: the record, the pet with its owner, the services' data and the people's names. */
    static Visit rowProjection() {
        var pv = ProjectionValues.INSTANCE;
        return recordProjection()
                .withPet(new Pet().withId(pv.i64)
                        .withName(pv.str)
                        .withSize(AnimalSize.M)
                        .withSpecies(new Species().withId(pv.str))
                        .withCustomer(new Customer().withId(pv.i64)
                                .withName(pv.str)))
                .withServices(pv.singletonList(new VisitService().withService(new Service().withId(pv.i64)
                        .withName(pv.str)
                        .withCategory(ServiceCategory.BATH)
                        .withColor(pv.str)
                        .withPrices(pv.singletonList(new ServicePrice().withSize(AnimalSize.M)
                                .withCents(pv.i32), null))), null))
                .withProfessional(new User().withId(pv.i64)
                        .withName(pv.str))
                .withEvents(pv.singletonList(new VisitEvent().withAt(LocalDateTime.MIN)
                        .withStatus(VisitStatus.SCHEDULED)
                        .withUser(new User().withId(pv.i64)
                                .withName(pv.str))
                        .withNote(pv.str), null));
    }

    /** The row of a visit read with {@link #rowProjection()}. */
    public static VisitRow rowOf(Visit visit) {
        var pet = visit.pet();
        var customer = pet == null ? null : pet.customer();
        var services = servicesOf(visit);
        var size = pet == null || pet.size() == null ? AnimalSize.M : pet.size();
        var price = 0;
        for (var service : services) {
            if (service.prices() != null) {
                price += service.prices()
                        .stream()
                        .filter(line -> line.size() == size)
                        .mapToInt(ServicePrice::cents)
                        .sum();
            }
        }
        var first = services.isEmpty() ? null : services.get(0);
        var events = visit.events() == null ? List.<VisitEventRow>of()
                : visit.events()
                        .stream()
                        .map(event -> new VisitEventRow(MINUTE.format(event.at()), event.status()
                                .name(), event.user() == null ? null
                                        : event.user()
                                                .id(),
                                event.user() == null ? "" : Objects.requireNonNullElse(event.user()
                                        .name(), ""), Objects.requireNonNullElse(event.note(), "")))
                        .toList();
        return new VisitRow(visit.id(), visit.unit() == null ? null
                : visit.unit()
                        .id(),
                pet == null ? null : pet.id(), services.stream()
                        .map(Service::id)
                        .toList(),
                visit.professional() == null ? null
                        : visit.professional()
                                .id(),
                MINUTE.format(visit.start()), MINUTE.format(visit.end()), visit.status()
                        .name(), Objects.requireNonNullElse(visit.notes(), ""), events,
                pet == null ? "" : Objects.requireNonNullElse(pet.name(), ""),
                pet == null || pet.species() == null ? "" : pet.species()
                        .id(),
                customer == null ? null : customer.id(), customer == null ? ""
                        : Objects.requireNonNullElse(customer.name(), ""),
                services.stream()
                        .map(service -> Objects.requireNonNullElse(service.name(), ""))
                        .toList(),
                first == null || first.category() == null ? "" : first.category()
                        .name(),
                first == null || first.color() == null ? "#888888" : first.color(),
                visit.professional() == null ? "" : Objects.requireNonNullElse(visit.professional()
                        .name(), ""), price);
    }

    private static List<Service> servicesOf(Visit visit) {
        return visit.services() == null ? List.of()
                : visit.services()
                        .stream()
                        .map(VisitService::service)
                        .filter(Objects::nonNull)
                        .toList();
    }

    /** The visit's row; {@code VISIT_NOT_FOUND} when there is none. */
    static VisitRow row(Long visitId, PetshopAmbient ambient) {
        var visit = visitId == null ? null
                : VisitRepository.BEAN.get()
                        .with(ambient)
                        .fetchById(visitId, rowProjection());
        if (visit == null) {
            throw new ApiException(VisitStructs.Error.VISIT_NOT_FOUND);
        }
        return rowOf(visit);
    }

    /** The rows of every visit that matches, in the criteria's order, block by block. */
    public static List<VisitRow> rows(VisitCriteria criteria, PetshopAmbient ambient) {
        var visits = VisitRepository.BEAN.get()
                .with(ambient);
        var rows = new ArrayList<VisitRow>();
        criteria.withProjection(rowProjection());
        for (var offset = 0;; offset += BLOCK) {
            var block = visits.fetch(criteria, offset, BLOCK);
            block.forEach(visit -> rows.add(rowOf(visit)));
            if (block.size() < BLOCK) {
                return rows;
            }
        }
    }

    /** The visit's record; {@code VISIT_NOT_FOUND} when there is none. */
    static Visit find(Long visitId, PetshopAmbient ambient) {
        var visit = visitId == null ? null
                : VisitRepository.BEAN.get()
                        .with(ambient)
                        .fetchById(visitId, recordProjection());
        if (visit == null) {
            throw new ApiException(VisitStructs.Error.VISIT_NOT_FOUND);
        }
        return visit;
    }

    // :: What the request asks

    /** The unit asked for, one of the caller's; their first when none is. */
    static long unitOf(Long asked, ApiContext context) {
        var units = UserUnits.of(context);
        var unitId = asked != null ? asked : units.isEmpty() ? null : units.get(0);
        if (unitId == null || !units.contains(unitId)) {
            throw new ApiException(VisitStructs.Error.UNIT_NOT_YOURS);
        }
        return unitId;
    }

    /** A day of the request, YYYY-MM-DD; {@code otherwise} when absent. */
    static LocalDate day(String text, String name, LocalDate otherwise) {
        if (text == null || text.isEmpty()) {
            return otherwise;
        }
        try {
            return LocalDate.parse(text);
        } catch (DateTimeParseException wrong) {
            throw new InvalidRequestException(name + ": a day, YYYY-MM-DD");
        }
    }

    /** A range of days, its end not before its start and at most {@code MAX_RANGE_DAYS} past it. */
    static LocalDate[] range(String from, String to, ApiContext context) {
        var first = day(from, "from", context.today());
        var last = day(to, "to", first);
        if (last.isBefore(first)) {
            throw new ApiException(VisitStructs.Error.RANGE_ORDER);
        }
        if (first.plusDays(VisitStructs.MAX_RANGE_DAYS)
                .isBefore(last)) {
            throw new ApiException(VisitStructs.Error.RANGE_MAX, Map.of("days", String.valueOf(
                    VisitStructs.MAX_RANGE_DAYS)));
        }
        return new LocalDate[] { first, last };
    }

    /** A visit's start, YYYY-MM-DDTHH:MM. */
    static LocalDateTime start(String text) {
        try {
            return LocalDateTime.parse(Objects.requireNonNull(text), MINUTE);
        } catch (DateTimeParseException | NullPointerException wrong) {
            throw new ApiException(VisitStructs.Error.INVALID_START);
        }
    }

    /** The notes, stripped: at most {@code max} letters. */
    static String notes(String text, int max) {
        var notes = text == null ? "" : text.strip();
        if (notes.length() > max) {
            throw new ApiException(VisitStructs.Error.INVALID_NOTES);
        }
        return notes;
    }

    /** The services asked for, in their order: at least one, every one there, all of one team. */
    static List<Service> services(List<Long> ids, PetshopAmbient ambient) {
        if (ids == null || ids.isEmpty()) {
            throw new ApiException(VisitStructs.Error.SERVICE_REQUIRED);
        }
        if (ids.stream()
                .anyMatch(Objects::isNull)) {
            throw new ApiException(VisitStructs.Error.SERVICE_MISSING);
        }
        var repository = ServiceRepository.BEAN.get()
                .with(ambient);
        var byId = new HashMap<Long, Service>();
        repository.fetch(new ServiceCriteria().serviceId()
                .in(new LinkedHashSet<>(ids))
                .withProjection(repository.newProjection()), 0, BLOCK)
                .forEach(service -> byId.put(service.id(), service));
        var services = new ArrayList<Service>();
        for (var id : ids) {
            var service = byId.get(id);
            if (service == null) {
                throw new ApiException(VisitStructs.Error.SERVICE_MISSING);
            }
            services.add(service);
        }
        var team = services.get(0)
                .category()
                .handledBy();
        if (services.stream()
                .anyMatch(service -> service.category()
                        .handledBy() != team)) {
            throw new ApiException(VisitStructs.Error.MIXED_PROFESSIONALS);
        }
        return services;
    }

    /** The user, with their profile and units; {@code PROFESSIONAL_MISSING} when there is none. */
    static User professional(Long userId) {
        var pv = ProjectionValues.INSTANCE;
        var user = userId == null ? null
                : UserRepository.BEAN.get()
                        .fetchById(userId, new User().withId(pv.i64)
                                .withName(pv.str)
                                .withProfile(Profile.MANAGER)
                                .withUnits(pv.singletonList(new Unit().withId(pv.i64), new UnitCriteria())));
        if (user == null) {
            throw new ApiException(VisitStructs.Error.PROFESSIONAL_MISSING);
        }
        return user;
    }

    // :: The rules of a time

    /** The unit with its hours and holidays. */
    public static Unit unit(long unitId) {
        var pv = ProjectionValues.INSTANCE;
        return UnitRepository.BEAN.get()
                .fetchById(unitId, new Unit().withId(pv.i64)
                        .withHours(pv.singletonList(new UnitHours().withWeekday(pv.i32)
                                .withOpensAt(LocalTime.MIN)
                                .withClosesAt(LocalTime.MIN), null))
                        .withHolidays(pv.singletonList(new UnitHoliday().withDay(LocalDate.MIN), null)));
    }

    /** The unit's hours on the day, in minutes; {@code null} when it is closed (a holiday, or its weekday). */
    public static int[] openHours(Unit unit, LocalDate date) {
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
                .map(hours -> new int[] { hours.opensAt()
                        .toSecondOfDay() / 60, hours.closesAt()
                                .toSecondOfDay() / 60 })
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
    static List<Busy> busyOf(long professionalId, LocalDate date, PetshopAmbient ambient) {
        var pv = ProjectionValues.INSTANCE;
        return VisitRepository.BEAN.get()
                .with(ambient)
                .fetch(new VisitCriteria().withProfessionalId(professionalId)
                        .status()
                        .ne(VisitStatus.CANCELLED)
                        .start()
                        .ge(date.minusDays(1)
                                .atStartOfDay())
                        .start()
                        .lt(date.plusDays(2)
                                .atStartOfDay())
                        .withProjection(new Visit().withId(pv.i64)
                                .withStart(LocalDateTime.MIN)
                                .withEnd(LocalDateTime.MIN)
                                .withServices(pv.singletonList(new VisitService().withService(new Service().withId(
                                        pv.i64)
                                        .withCategory(ServiceCategory.BATH)), null))), 0, BLOCK)
                .stream()
                .map(visit -> {
                    var services = servicesOf(visit);
                    return new Busy(visit.id(), visit.start(), visit.end(), services.isEmpty() || services.get(0)
                            .category() != ServiceCategory.BOARDING);
                })
                .toList();
    }

    /** A visit of the list that overlaps the interval, besides {@code ignoreId}; {@code null} for none. */
    static Busy overlapping(List<Busy> busy, LocalDateTime start, LocalDateTime end, Long ignoreId) {
        return busy.stream()
                .filter(visit -> visit.blocks() && !Objects.equals(visit.id(), ignoreId) && visit.start()
                        .isBefore(end) && visit.end()
                                .isAfter(start))
                .min(Comparator.comparing(Busy::start))
                .orElse(null);
    }

    /**
     * Checks a time for the services with the professional: their team, the unit's roster on the day, its hours and the
     * professional's other visits (the reception has no conflicts); answers when it ends.
     */
    static LocalDateTime checkSlot(long unitId, List<Service> services, User professional, LocalDateTime start,
            Long ignoreId, PetshopAmbient ambient) {
        var team = services.get(0)
                .category()
                .handledBy();
        if (!provides(professional, team)) {
            throw new ApiException(VisitStructs.Error.NOT_PROVIDED, Map.of("professional", professional.name(),
                    "service", services.get(0)
                            .name()
                            .toLowerCase()));
        }
        var date = start.toLocalDate();
        var units = unitsOf(professional);
        if (!units.contains(unitId) || units.size() > 1 && workUnitOf(professional, date) != unitId) {
            throw new ApiException(VisitStructs.Error.NOT_WORKING, Map.of("professional", professional.name(), "date",
                    date.toString()));
        }
        var hours = openHours(unit(unitId), date);
        if (hours == null) {
            throw new ApiException(VisitStructs.Error.CLOSED);
        }
        var minutes = services.stream()
                .mapToInt(Service::minutes)
                .sum();
        var opens = date.atStartOfDay()
                .plusMinutes(hours[0]);
        var closes = date.atStartOfDay()
                .plusMinutes(hours[1]);
        var end = start.plusMinutes(minutes);
        if (team == Profile.RECEPTIONIST && end.isAfter(closes)) {
            end = closes;
        }
        if (start.isBefore(opens) || end.isAfter(closes)) {
            throw new ApiException(VisitStructs.Error.OUTSIDE_HOURS);
        }
        if (team != Profile.RECEPTIONIST) {
            var other = overlapping(busyOf(professional.id(), date, ambient), start, end, ignoreId);
            if (other != null) {
                throw new ApiException(VisitStructs.Error.OVERLAP, Map.of("professional", professional.name(), "start",
                        TIME.format(other.start()), "end", TIME.format(other.end())));
            }
        }
        return end;
    }
}
