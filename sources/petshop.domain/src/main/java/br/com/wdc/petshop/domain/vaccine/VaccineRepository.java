package br.com.wdc.petshop.domain.vaccine;

import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicReference;

import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.framework.domain.repository.Repository;
import br.com.wdc.petshop.domain.AmbientRepository;
import br.com.wdc.petshop.domain.pet.Pet;

/** The vaccines. The name is translated. Without ordering, by key. A delete needs a criterion. */
public interface VaccineRepository
        extends Repository<Vaccine, VaccineCriteria, Long>, AmbientRepository<VaccineRepository> {

    AtomicReference<VaccineRepository> BEAN = new AtomicReference<>();

    @Override
    default Vaccine newProjection() {
        var pv = ProjectionValues.INSTANCE;
        return new Vaccine()
                .withId(pv.i64)
                .withPet(new Pet().withId(pv.i64))
                .withName(pv.str)
                .withDate(LocalDate.MIN)
                .withBatch(pv.str)
                .withNext(LocalDate.MIN);
    }

    @Override
    default Vaccine fetchById(Long vaccineId, Vaccine projection) {
        if (vaccineId == null) {
            return null;
        }
        var found = fetch(new VaccineCriteria()
                .withVaccineId(vaccineId)
                .withProjection(projection != null ? projection : newProjection()), 0, 1);
        return found.isEmpty() ? null : found.get(0);
    }
}
