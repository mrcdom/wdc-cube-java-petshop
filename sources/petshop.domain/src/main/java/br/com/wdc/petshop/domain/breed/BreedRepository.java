package br.com.wdc.petshop.domain.breed;

import static br.com.wdc.framework.domain.projection.ProjectionValues.PV;

import java.util.concurrent.atomic.AtomicReference;

import br.com.wdc.framework.domain.repository.Repository;
import br.com.wdc.petshop.domain.AmbientRepository;
import br.com.wdc.petshop.domain.AnimalSize;
import br.com.wdc.petshop.domain.species.Species;

/**
 * The breeds. The group and the name are translated (read and written in the ambient's language). Without ordering,
 * by key. A delete names its breed by key.
 */
public interface BreedRepository extends Repository<Breed, BreedCriteria, Long>, AmbientRepository<BreedRepository> {

    AtomicReference<BreedRepository> BEAN = new AtomicReference<>();

    /** What a read brings when the criteria does not say: the fields and the species' key. */
    @Override
    default Breed newProjection() {
        return new Breed()
                .withId(PV.i64)
                .withSpecies(new Species().withId(PV.str))
                .withGroup(PV.str)
                .withName(PV.str)
                // a projection asks for a field by giving it a value: any size asks for the size
                .withSize(AnimalSize.M);
    }

    /** Lookup by key; {@code null} projects {@link #newProjection()}. {@code null} when there is no such breed. */
    @Override
    default Breed fetchById(Long breedId, Breed projection) {
        if (breedId == null) {
            return null;
        }
        var found = fetch(new BreedCriteria()
                .withBreedId(breedId)
                .withProjection(projection != null ? projection : newProjection()), 0, 1);
        return found.isEmpty() ? null : found.get(0);
    }
}
