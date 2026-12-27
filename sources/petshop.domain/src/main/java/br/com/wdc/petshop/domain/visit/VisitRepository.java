package br.com.wdc.petshop.domain.visit;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.framework.domain.repository.Repository;
import br.com.wdc.petshop.domain.AmbientRepository;
import br.com.wdc.petshop.domain.pet.Pet;
import br.com.wdc.petshop.domain.unit.Unit;
import br.com.wdc.petshop.domain.user.User;

/**
 * The visits. The notes are translated. The services and the timeline are owned: the services are rewritten when
 * projected and changed; the events are compared by position (the timeline only grows): a changed one is updated (its
 * note in the ambient's language), a new one inserted ({@code noteTexts}: every column), a missing one deleted. A
 * delete needs a criterion; the owned lists go along.
 *
 * <p>
 * The aggregates are the reports' reads: one statement each over the visits the criteria match (its projection and
 * order aside), without the row cap (one entry per group).
 * </p>
 */
public interface VisitRepository extends Repository<Visit, VisitCriteria, Long>, AmbientRepository<VisitRepository> {

    AtomicReference<VisitRepository> BEAN = new AtomicReference<>();

    @Override
    default Visit newProjection() {
        var pv = ProjectionValues.INSTANCE;
        return new Visit()
                .withId(pv.i64)
                .withUnit(new Unit().withId(pv.i64))
                .withPet(new Pet().withId(pv.i64))
                .withProfessional(new User().withId(pv.i64))
                .withStart(LocalDateTime.MIN)
                .withEnd(LocalDateTime.MIN)
                .withStatus(VisitStatus.SCHEDULED)
                .withNotes(pv.str);
    }

    @Override
    default Visit fetchById(Long visitId, Visit projection) {
        if (visitId == null) {
            return null;
        }
        var found = fetch(new VisitCriteria()
                .withVisitId(visitId)
                .withProjection(projection != null ? projection : newProjection()), 0, 1);
        return found.isEmpty() ? null : found.get(0);
    }

    /** The visits per day and first service, by day, then service (none last). */
    List<VisitDayCount> countsByDay(VisitCriteria criteria);

    /**
     * The service lines per unit, service and the pet's size, by unit, then the group's first line in the unit. The
     * lines without a service, and the visits whose pet is gone, are left out.
     */
    List<VisitServiceLines> serviceLines(VisitCriteria criteria);

    /** The different pets the visits saw, per breed (the pets without a breed left out), by breed. */
    List<VisitedBreed> visitedPetsByBreed(VisitCriteria criteria);
}
