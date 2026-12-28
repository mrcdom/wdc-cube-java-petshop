package br.com.wdc.petshop.api.impl.visit;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.domain.projection.ProjectionValues;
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
                                .withCents(pv.i32), null))),
                        null))
                .withProfessional(new User().withId(pv.i64)
                        .withName(pv.str))
                .withEvents(pv.singletonList(new VisitEvent().withAt(LocalDateTime.MIN)
                        .withStatus(VisitStatus.SCHEDULED)
                        .withUser(new User().withId(pv.i64)
                                .withName(pv.str))
                        .withNote(pv.str), null));
    }

    /** The row of a visit read with {@link #rowProjection()}. */
    static VisitRow rowOf(Visit visit) {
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
                        .map(event -> new VisitEventRow(MINUTE.format(event.at()), Codes.as(
                                VisitStructs.VisitStatus.class, event.status()),
                                event.user() == null ? null
                                        : event.user()
                                                .id(),
                                event.user() == null ? ""
                                        : Objects.requireNonNullElse(event.user()
                                                .name(), ""),
                                Objects.requireNonNullElse(event.note(), "")))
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
                MINUTE.format(visit.start()), MINUTE.format(visit.end()), Codes.as(
                        VisitStructs.VisitStatus.class, visit.status()),
                Objects.requireNonNullElse(visit.notes(), ""), events,
                pet == null ? "" : Objects.requireNonNullElse(pet.name(), ""),
                pet == null || pet.species() == null ? ""
                        : pet.species()
                                .id(),
                customer == null ? null : customer.id(), customer == null ? ""
                        : Objects.requireNonNullElse(customer.name(), ""),
                services.stream()
                        .map(service -> Objects.requireNonNullElse(service.name(), ""))
                        .toList(),
                first == null ? null : Codes.as(ServiceStructs.ServiceCategory.class, first.category()),
                first == null || first.color() == null ? "#888888" : first.color(),
                visit.professional() == null ? ""
                        : Objects.requireNonNullElse(visit.professional()
                                .name(), ""),
                price);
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

}
