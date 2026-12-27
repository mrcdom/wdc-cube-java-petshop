package br.com.wdc.petshop.domain;

/**
 * A repository that reads or writes what depends on the request (pet shop D25): its {@code BEAN} answers in the
 * defaults ({@link PetshopAmbient#defaults}), and {@link #with} a copy bound to a request's ambient, for its reads and
 * its writes. {@code XxxRepository.BEAN.get().with(ambient).fetch(criteria)}.
 *
 * @param <R> the repository's own interface
 */
public interface AmbientRepository<R> {

    /** A copy of this repository that reads and writes in {@code ambient}. */
    R with(PetshopAmbient ambient);

    /** The ambient this repository reads and writes in. */
    PetshopAmbient ambient();
}
