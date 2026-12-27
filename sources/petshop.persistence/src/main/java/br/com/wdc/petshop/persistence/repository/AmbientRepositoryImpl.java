package br.com.wdc.petshop.persistence.repository;

import java.time.Clock;

import org.jooq.DSLContext;

import br.com.wdc.framework.jooq.QueryContext;
import br.com.wdc.petshop.domain.PetshopAmbient;

/**
 * A repository bound to an ambient (pet shop D25): {@code null} for the {@code BEAN}'s, which answers in the defaults
 * of the moment it is asked ({@link PetshopAmbient#defaults}), so that its day is today's.
 */
public abstract class AmbientRepositoryImpl extends BaseRepositoryImpl {

    private final PetshopAmbient ambient;

    protected AmbientRepositoryImpl(PetshopAmbient ambient) {
        this.ambient = ambient;
    }

    /** The ambient the reads and writes are in. */
    public PetshopAmbient ambient() {
        return this.ambient != null ? this.ambient : PetshopAmbient.defaults(Clock.systemDefaultZone());
    }

    /** A query context of the current connection, in this repository's ambient: for a statement of its own. */
    protected QueryContext queryContext() {
        return queryContext(dsl());
    }

    protected QueryContext queryContext(DSLContext dsl) {
        return new QueryContext(dsl, ambient());
    }
}
