package br.com.wdc.petshop.domain.pet;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.framework.domain.repository.Repository;
import br.com.wdc.petshop.domain.AmbientRepository;
import br.com.wdc.petshop.domain.filerecord.FileRecord;
import br.com.wdc.petshop.domain.AnimalSize;
import br.com.wdc.petshop.domain.breed.Breed;
import br.com.wdc.petshop.domain.customer.Customer;
import br.com.wdc.petshop.domain.species.Species;

/**
 * The pets. The coat and the allergies are translated. The weighings and the photos are owned: an insert writes them,
 * an update rewrites them when projected and changed, a delete takes them along (the photos' files stay: the caller
 * removes them). The main photo is a file, by key. A delete needs a criterion; the caller deletes the vaccines and the
 * medical notes, and unlinks the offspring, first.
 */
public interface PetRepository extends Repository<Pet, PetCriteria, Long>, AmbientRepository<PetRepository> {

    AtomicReference<PetRepository> BEAN = new AtomicReference<>();

    /** How many each criteria picks, in their order, in one query: a filter panel's counts, the others' filters kept. */
    List<Integer> countEach(List<PetCriteria> criteria);

    /** What a read brings when the criteria does not say: the fields and the foreign keys, no lists. */
    @Override
    default Pet newProjection() {
        var pv = ProjectionValues.INSTANCE;
        return new Pet()
                .withId(pv.i64)
                .withCustomer(new Customer().withId(pv.i64))
                .withName(pv.str)
                .withSpecies(new Species().withId(pv.str))
                .withBreed(new Breed().withId(pv.i64))
                // a projection asks for an enum by giving it any value
                .withSize(AnimalSize.M)
                .withSex(PetSex.M)
                .withCoat(pv.str)
                .withBirth(LocalDate.MIN)
                .withNeutered(pv.bool)
                .withFather(new Pet().withId(pv.i64))
                .withMother(new Pet().withId(pv.i64))
                .withMainPhoto(new FileRecord().withId(pv.i64))
                .withAllergies(pv.str);
    }

    /** Lookup by key; {@code null} projects {@link #newProjection()}. {@code null} when there is no such pet. */
    @Override
    default Pet fetchById(Long petId, Pet projection) {
        if (petId == null) {
            return null;
        }
        var found = fetch(new PetCriteria()
                .withPetId(petId)
                .withProjection(projection != null ? projection : newProjection()), 0, 1);
        return found.isEmpty() ? null : found.get(0);
    }
}
