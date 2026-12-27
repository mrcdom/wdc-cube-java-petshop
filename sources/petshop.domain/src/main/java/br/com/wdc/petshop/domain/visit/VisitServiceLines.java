package br.com.wdc.petshop.domain.visit;

import br.com.wdc.petshop.domain.AnimalSize;

/**
 * The service lines of a unit's visits for a service and a pet's size ({@link VisitRepository#serviceLines}).
 *
 * @param size          the pet's size today, not the visit's
 * @param firstVisitId  with {@code firstPosition}, the group's first line in the unit: lets the caller keep the order
 *                      the sizes first appear in
 */
public record VisitServiceLines(long unitId, long serviceId, AnimalSize size, long lines, long firstVisitId,
        int firstPosition) {
}
