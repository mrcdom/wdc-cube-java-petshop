package br.com.wdc.petshop.api.impl.visit;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.api.server.ApiContext;
import br.com.wdc.framework.domain.exception.InvalidRequestException;
import br.com.wdc.petshop.api.impl.Blocks;
import br.com.wdc.petshop.api.visit.VisitStructs;
import br.com.wdc.petshop.domain.PetshopAmbient;
import br.com.wdc.petshop.domain.service.Service;
import br.com.wdc.petshop.domain.service.ServiceCriteria;
import br.com.wdc.petshop.domain.service.ServiceRepository;

/**
 * What the schedule's actions receive, read and checked: a day, a range of days, a start, the notes, and the services
 * asked for (at least one, each there, all of one team), in the request's ambient.
 */
final class AuxVisitFieldsReader {

    private final ServiceRepository services;

    AuxVisitFieldsReader(PetshopAmbient ambient) {
        this.services = ServiceRepository.BEAN.get()
                .with(ambient);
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
            return LocalDateTime.parse(Objects.requireNonNull(text), AuxVisitRows.MINUTE);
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
    List<Service> services(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new ApiException(VisitStructs.Error.SERVICE_REQUIRED);
        }
        if (ids.stream()
                .anyMatch(Objects::isNull)) {
            throw new ApiException(VisitStructs.Error.SERVICE_MISSING);
        }
        var byId = new HashMap<Long, Service>();
        this.services.fetch(new ServiceCriteria().serviceId()
                .in(new LinkedHashSet<>(ids))
                .withProjection(this.services.newProjection()), 0, Blocks.SIZE)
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
}
