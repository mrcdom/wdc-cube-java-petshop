package br.com.wdc.petshop.presentation.presenter.restricted.dashboard;

import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.cube.Download;
import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;

/** The month's goal. */
public class GoalCardScope extends Scope {

    public static final String CLASS_ID = "a266898c1477";

    /** First and last in the stack: the one does not move up, the other down. */
    public final Prop<Boolean> first = prop(false);

    public final Prop<Boolean> last = prop(false);

    /** Waiting for the dashboard's figures. */
    public final Prop<Boolean> loading = prop(true);

    public final Event onMoveUp = event(1);

    public final Event onMoveDown = event(2);

    public final Event onRemove = event(3);

    /** In cents. */
    public final Prop<Long> monthly = prop(0L);

    public final Prop<Long> achieved = prop(0L);


}
