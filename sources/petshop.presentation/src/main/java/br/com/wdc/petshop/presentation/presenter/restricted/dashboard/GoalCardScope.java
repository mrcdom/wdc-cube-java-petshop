package br.com.wdc.petshop.presentation.presenter.restricted.dashboard;

import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;

/** The month's goal. */
public class GoalCardScope extends Scope {

    public static final String CLASS_ID = "a266898c1477";

    /** First and last in the stack: the one does not move up, the other down. */
    public final Prop<Boolean> first = prop("first", false);

    public final Prop<Boolean> last = prop("last", false);

    /** Waiting for the dashboard's figures. */
    public final Prop<Boolean> loading = prop("loading", true);

    public final Event onMoveUp = event(1);

    public final Event onMoveDown = event(2);

    public final Event onRemove = event(3);

    /** In cents. */
    public final Prop<Long> monthly = prop("monthly", 0L);

    public final Prop<Long> achieved = prop("achieved", 0L);

}
