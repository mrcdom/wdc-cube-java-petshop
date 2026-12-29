package br.com.wdc.petshop.persistence.repository;

import org.jooq.DSLContext;

import br.com.wdc.framework.domain.criteria.Criteria;
import br.com.wdc.framework.domain.criteria.Criterion;
import br.com.wdc.framework.domain.exception.InvalidRequestException;
import br.com.wdc.petshop.persistence.PetshopDSLContext;

/** What every repository of the pet shop shares: its jOOQ context and the guards of its writes. */
public abstract class BaseRepositoryImpl {

    /** Only a repository extends it. */
    protected BaseRepositoryImpl() {
    }

    protected static DSLContext dsl() {
        return PetshopDSLContext.current();
    }

    /**
     * Refuses a delete whose criteria set none of the entity's own fields: it would translate to no condition, and take
     * every row (framework ADR 0095, 0097).
     */
    protected static void requireFilter(String entity, Criteria criteria) {
        if (criteria == null || criteria.criterions()
                .stream()
                .noneMatch(Criterion::isSet)) {
            throw new InvalidRequestException("delete of " + entity + " without any criterion");
        }
    }

    /** The key of a write that needs one: {@code null} is the caller's mistake. */
    protected static <K> K requireKey(K key, String what) {
        if (key == null) {
            throw new InvalidRequestException(what + " without the key");
        }
        return key;
    }
}
