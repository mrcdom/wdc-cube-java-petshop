package br.com.wdc.petshop.domain;

/**
 * A term of an ordering: a field the entity offers to order by, ascending or descending. The tie is broken by the key,
 * ascending.
 *
 * @param <F> the entity's orderable fields
 */
public record SortTerm<F extends Enum<F>>(F field, boolean descending) {

    public static <F extends Enum<F>> SortTerm<F> asc(F field) {
        return new SortTerm<>(field, false);
    }

    public static <F extends Enum<F>> SortTerm<F> desc(F field) {
        return new SortTerm<>(field, true);
    }
}
