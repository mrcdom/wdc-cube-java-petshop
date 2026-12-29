package br.com.wdc.petshop.tests;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

import org.jooq.ExecuteContext;
import org.jooq.ExecuteListener;
import org.jooq.ExecuteListenerProvider;
import org.jooq.impl.DSL;
import org.jooq.impl.DefaultExecuteListenerProvider;

import br.com.wdc.petshop.persistence.PetshopDSLContext;

/**
 * The SQL statements a piece of work runs on this thread (a batch counts once): the repositories' context, with a
 * listener that counts, given to the thread for the work (PetshopDSLContext.over).
 */
final class Statements {

    private Statements() {
    }

    record Counted<T>(T value, int statements) {
    }

    static <T> Counted<T> of(Supplier<T> work) {
        var count = new AtomicInteger();
        var base = PetshopDSLContext.BEAN.get()
                .configuration();
        var providers = new ArrayList<>(List.of(base.executeListenerProviders()));
        providers.add(new DefaultExecuteListenerProvider(new ExecuteListener() {
            private static final long serialVersionUID = 1L;

            @Override
            public void executeStart(ExecuteContext ctx) {
                count.incrementAndGet();
            }
        }));
        var dsl = DSL.using(base.derive(providers.toArray(ExecuteListenerProvider[]::new)));
        var value = PetshopDSLContext.over(dsl, work);
        return new Counted<>(value, count.get());
    }
}
