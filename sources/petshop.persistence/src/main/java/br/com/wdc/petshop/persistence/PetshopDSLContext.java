package br.com.wdc.petshop.persistence;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

import org.jooq.DSLContext;

/**
 * The pet shop's jOOQ context: the module's ({@link #BEAN}, over the connection pool and aware of the transaction in
 * progress), or one a thread was given for a while ({@link #over}: the seed, over the connection it writes with).
 */
public final class PetshopDSLContext {

    public static final AtomicReference<DSLContext> BEAN = new AtomicReference<>();

    private static final ThreadLocal<DSLContext> OVER = new ThreadLocal<>();

    private PetshopDSLContext() {
    }

    /** The context of this thread: the one {@link #over} gave, or the module's. */
    public static DSLContext current() {
        var over = OVER.get();
        return over != null ? over : BEAN.get();
    }

    /** Runs {@code work} with {@code dsl} as this thread's context; other threads keep the module's. */
    public static <T> T over(DSLContext dsl, Supplier<T> work) {
        Objects.requireNonNull(dsl, "dsl");
        var before = OVER.get();
        OVER.set(dsl);
        try {
            return work.get();
        } finally {
            if (before != null) {
                OVER.set(before);
            } else {
                OVER.remove();
            }
        }
    }
}
