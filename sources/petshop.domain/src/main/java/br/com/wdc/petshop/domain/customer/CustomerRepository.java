package br.com.wdc.petshop.domain.customer;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.framework.domain.repository.Repository;
import br.com.wdc.petshop.domain.AmbientRepository;
import br.com.wdc.petshop.domain.unit.Unit;

/**
 * The customers. The pet count and the situation are derived (read-only): asked in a projection, ignored on a write;
 * the situation is on the ambient's day. The phones are owned: an insert writes them, an update rewrites them when
 * projected and changed, a delete takes them along. A delete needs a criterion (none would take every customer); the
 * caller checks the pets, visits and sales first.
 */
public interface CustomerRepository
        extends Repository<Customer, CustomerCriteria, Long>, AmbientRepository<CustomerRepository> {

    AtomicReference<CustomerRepository> BEAN = new AtomicReference<>();

    /** How many each criteria picks, in their order, in one query: a filter panel's counts, the others' filters kept. */
    List<Integer> countEach(List<CustomerCriteria> criteria);

    /**
     * The referrals of the customers {@code criteria} picks (those referred by someone), by the customer's key: two keys
     * each, for a network of every customer; not capped, as the other totals.
     */
    List<CustomerReferral> referrals(CustomerCriteria criteria);

    /** What a read brings when the criteria does not say: the fields and the foreign keys, no lists. */
    @Override
    default Customer newProjection() {
        var pv = ProjectionValues.INSTANCE;
        return new Customer()
                .withId(pv.i64)
                .withName(pv.str)
                .withCpf(pv.str)
                .withEmail(pv.str)
                .withCep(pv.str)
                .withAddress(pv.str)
                .withReferredBy(new Customer().withId(pv.i64))
                .withMarketing(pv.bool)
                .withBalance(pv.i32)
                .withCreatedAt(LocalDateTime.MIN)
                .withUnit(new Unit().withId(pv.i64));
    }

    /** Lookup by key; {@code null} projects {@link #newProjection()}. {@code null} when there is no such customer. */
    @Override
    default Customer fetchById(Long customerId, Customer projection) {
        if (customerId == null) {
            return null;
        }
        var found = fetch(new CustomerCriteria()
                .withCustomerId(customerId)
                .withProjection(projection != null ? projection : newProjection()), 0, 1);
        return found.isEmpty() ? null : found.get(0);
    }
}
