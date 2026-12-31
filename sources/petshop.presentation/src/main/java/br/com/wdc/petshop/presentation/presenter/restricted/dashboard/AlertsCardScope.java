package br.com.wdc.petshop.presentation.presenter.restricted.dashboard;

import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;

/** The stock's alerts. */
public class AlertsCardScope extends Scope {

    public static final String CLASS_ID = "fca22e528f60";

    /** First and last in the stack: the one does not move up, the other down. */
    public final Prop<Boolean> first = prop("first", false);

    public final Prop<Boolean> last = prop("last", false);

    /** Waiting for the dashboard's figures. */
    public final Prop<Boolean> loading = prop("loading", true);

    public final Event onMoveUp = event(1);

    public final Event onMoveDown = event(2);

    public final Event onRemove = event(3);

    public final Prop<Long> lowStock = prop("lowStock", 0L);

    public final Prop<Long> expiring = prop("expiring", 0L);

    public final Event onOpenStock = event(4);

}
