package br.com.wdc.petshop.domain.visit;

import java.time.LocalDate;

/**
 * The visits of a day whose first service is the same ({@link VisitRepository#countsByDay}).
 *
 * @param firstServiceId the service of the visit's first line; {@code null} for a visit with none
 */
public record VisitDayCount(LocalDate day, Long firstServiceId, long count) {
}
