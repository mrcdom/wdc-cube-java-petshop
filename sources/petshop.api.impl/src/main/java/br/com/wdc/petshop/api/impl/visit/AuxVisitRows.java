package br.com.wdc.petshop.api.impl.visit;

import static br.com.wdc.framework.domain.projection.ProjectionValues.PV;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

import br.com.wdc.petshop.api.impl.Codes;
import br.com.wdc.petshop.api.service.ServiceStructs;
import br.com.wdc.petshop.api.visit.VisitStructs;
import br.com.wdc.petshop.api.visit.VisitStructs.VisitEventRow;
import br.com.wdc.petshop.api.visit.VisitStructs.VisitRow;
import br.com.wdc.petshop.domain.AnimalSize;
import br.com.wdc.petshop.domain.customer.Customer;
import br.com.wdc.petshop.domain.pet.Pet;
import br.com.wdc.petshop.domain.service.Service;
import br.com.wdc.petshop.domain.service.ServiceCategory;
import br.com.wdc.petshop.domain.service.ServicePrice;
import br.com.wdc.petshop.domain.species.Species;
import br.com.wdc.petshop.domain.unit.Unit;
import br.com.wdc.petshop.domain.user.User;
import br.com.wdc.petshop.domain.visit.Visit;
import br.com.wdc.petshop.domain.visit.VisitEvent;
import br.com.wdc.petshop.domain.visit.VisitService;
import br.com.wdc.petshop.domain.visit.VisitStatus;

/**
 * A visit mapped: the projections the actions read and write it with, and its row, with the pet and its owner, the
 * services and the people's names.
 */
final class AuxVisitRows {

    /** A visit's start and end, as the actions write them. */
    static final DateTimeFormatter MINUTE = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

    /** A time of day. */
    static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private AuxVisitRows() {
    }

    // :: Projections and rows

    /** The record's fields: what a change writes back. */
    static Visit recordProjection() {
        return new Visit()
                .withId(PV.i64)
                .withUnit(new Unit().withId(PV.i64))
                .withPet(new Pet().withId(PV.i64))
                .withServices(PV.singletonList(new VisitService().withService(new Service().withId(PV.i64)), null))
                .withProfessional(new User().withId(PV.i64))
                .withStart(LocalDateTime.MIN)
                .withEnd(LocalDateTime.MIN)
                .withStatus(VisitStatus.SCHEDULED)
                .withNotes(PV.str)
                .withEvents(PV.singletonList(new VisitEvent()
                        .withAt(LocalDateTime.MIN)
                        .withStatus(VisitStatus.SCHEDULED)
                        .withUser(new User().withId(PV.i64))
                        .withNote(PV.str), null));
    }

    /** The schedule's row: the record, the pet with its owner, the services' data and the people's names. */
    static Visit rowProjection() {
        return recordProjection()
                .withPet(new Pet()
                        .withId(PV.i64)
                        .withName(PV.str)
                        .withSize(AnimalSize.M)
                        .withSpecies(new Species().withId(PV.str))
                        .withCustomer(new Customer()
                                .withId(PV.i64)
                                .withName(PV.str)))
                .withServices(PV.singletonList(new VisitService().withService(new Service()
                        .withId(PV.i64)
                        .withName(PV.str)
                        .withCategory(ServiceCategory.BATH)
                        .withColor(PV.str)
                        .withPrices(PV.singletonList(new ServicePrice()
                                .withSize(AnimalSize.M)
                                .withCents(PV.i32), null))),
                        null))
                .withProfessional(new User()
                        .withId(PV.i64)
                        .withName(PV.str))
                .withEvents(PV.singletonList(new VisitEvent()
                        .withAt(LocalDateTime.MIN)
                        .withStatus(VisitStatus.SCHEDULED)
                        .withUser(new User()
                                .withId(PV.i64)
                                .withName(PV.str))
                        .withNote(PV.str), null));
    }

    /** The row of a visit read with {@link #rowProjection()}. */
    static VisitRow rowOf(Visit visit) {
        var pet = visit.pet();
        var customer = pet == null ? null : pet.customer();
        var services = servicesOf(visit);
        var size = pet == null || pet.size() == null ? AnimalSize.M : pet.size();
        var price = services.stream()
                .filter(service -> service.prices() != null)
                .flatMap(service -> service.prices()
                        .stream())
                .filter(line -> line.size() == size)
                .mapToInt(ServicePrice::cents)
                .sum();
        var first = services.isEmpty() ? null : services.get(0);
        var events = visit.events() == null ? List.<VisitEventRow>of()
                : visit.events()
                        .stream()
                        .map(event -> new VisitEventRow(MINUTE.format(event.at()), Codes.as(
                                VisitStructs.VisitStatus.class, event.status()),
                                idOf(event.user()),
                                nameOf(event.user()),
                                Objects.requireNonNullElse(event.note(), "")))
                        .toList();
        var species = fieldOf(pet, Pet::species);
        return new VisitRow(visit.id(), fieldOf(visit.unit(), Unit::id), fieldOf(pet, Pet::id), services.stream()
                .map(Service::id)
                .toList(), fieldOf(visit.professional(), User::id), MINUTE.format(visit.start()), MINUTE.format(visit
                        .end()), Codes.as(VisitStructs.VisitStatus.class, visit.status()), Objects.requireNonNullElse(
                                visit.notes(), ""), events, text(fieldOf(pet, Pet::name)), text(fieldOf(species,
                                        Species::id)), fieldOf(customer, Customer::id), text(fieldOf(customer,
                                                Customer::name)), services.stream()
                                                        .map(service -> text(service.name()))
                                                        .toList(),
                first == null ? null : Codes.as(ServiceStructs.ServiceCategory.class, first.category()),
                Objects.requireNonNullElse(fieldOf(first, Service::color), "#888888"), text(fieldOf(visit
                        .professional(), User::name)), price);
    }

    /** A field of {@code bean}; {@code null} when there is no bean. */
    private static <T, V> V fieldOf(T bean, Function<T, V> field) {
        return bean == null ? null : field.apply(bean);
    }

    private static String text(String value) {
        return value == null ? "" : value;
    }

    static List<Service> servicesOf(Visit visit) {
        return visit.services() == null ? List.of()
                : visit.services()
                        .stream()
                        .map(VisitService::service)
                        .filter(Objects::nonNull)
                        .toList();
    }

    // :: What the request asks

    // :: The rules of a time

    private static String nameOf(User user) {
        return user == null ? "" : Objects.requireNonNullElse(user.name(), "");
    }

    private static Long idOf(User user) {
        return user == null ? null : user.id();
    }
}
