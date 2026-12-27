package br.com.wdc.petshop.domain.species;

import java.util.concurrent.atomic.AtomicReference;

import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.framework.domain.repository.Repository;
import br.com.wdc.petshop.domain.AmbientRepository;

/**
 * The species. The key is a code; the name is translated (read and written in the ambient's language). Without
 * ordering, the order they were made in. A delete names its species by key.
 */
public interface SpeciesRepository
        extends Repository<Species, SpeciesCriteria, String>, AmbientRepository<SpeciesRepository> {

    AtomicReference<SpeciesRepository> BEAN = new AtomicReference<>();

    /** What a read brings when the criteria does not say: the key and the name, no breeds. */
    @Override
    default Species newProjection() {
        var pv = ProjectionValues.INSTANCE;
        return new Species()
                .withId(pv.str)
                .withName(pv.str);
    }

    /** Lookup by key; {@code null} projects {@link #newProjection()}. {@code null} when there is no such species. */
    @Override
    default Species fetchById(String speciesId, Species projection) {
        if (speciesId == null) {
            return null;
        }
        var found = fetch(new SpeciesCriteria()
                .withSpeciesId(speciesId)
                .withProjection(projection != null ? projection : newProjection()), 0, 1);
        return found.isEmpty() ? null : found.get(0);
    }
}
