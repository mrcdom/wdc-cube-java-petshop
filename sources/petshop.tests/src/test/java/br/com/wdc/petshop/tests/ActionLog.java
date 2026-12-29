package br.com.wdc.petshop.tests;

import java.util.ArrayList;
import java.util.List;

import br.com.wdc.framework.api.ActionRunner;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.cube.session.SessionApplication.ActionsOf;
import br.com.wdc.framework.commons.concurrent.ProgressSink;

/** The actions an application's presenters run, each with the SQL statements it ran ({@link Statements}). */
final class ActionLog {

    /** An action run: its class's simple name, and its statements. */
    record Run(String action, int statements) {
    }

    private final List<Run> runs = new ArrayList<>();

    /** {@code actions}, each action run noted here. */
    ActionsOf recording(ActionsOf actions) {
        return (session, clientAddress, locale, clock) -> {
            var runner = actions.of(session, clientAddress, locale, clock);
            return new ActionRunner() {
                @Override
                public <O> O run(ApiAction<O> action) {
                    var counted = Statements.of(() -> runner.run(action));
                    note(action, counted.statements());
                    return counted.value();
                }

                @Override
                public <O, P> O run(ApiAction.Reporting<O, P> action, ProgressSink<? super P> progress) {
                    var counted = Statements.of(() -> runner.run(action, progress));
                    note(action, counted.statements());
                    return counted.value();
                }
            };
        };
    }

    private synchronized void note(ApiAction<?> action, int statements) {
        this.runs.add(new Run(action.getClass()
                .getSimpleName(), statements));
    }

    /** The actions run since the last call, in their order, and forgets them. */
    synchronized List<Run> drain() {
        var run = List.copyOf(this.runs);
        this.runs.clear();
        return run;
    }
}
