package br.com.wdc.petshop.presentation.presenter.restricted.dashboard;

import java.time.LocalDate;
import java.util.List;

import br.com.wdc.framework.cube.ErrorProp;
import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.framework.cube.ScopesProp;
import br.com.wdc.petshop.i18n.Message;

/** The dashboard ({@link DashboardPresenter}): the period picker, the cards stacked, and those that can be added. */
public class DashboardScope extends Scope {

    public static final String CLASS_ID = "5b3da181eb01";

    /** Today, once the figures came. */
    public final Prop<LocalDate> date = prop();

    public final Prop<Scope> periodPicker = prop();

    /** The cards, in the address's order. */
    public final ScopesProp<Scope> cards = scopes();

    /** The cards out of the stack, in the menu's order. */
    public final Prop<List<DashboardCardKind>> hidden = prop(List.of());

    /** The stack is the default one. */
    public final Prop<Boolean> isDefault = prop(true);

    public final Prop<Boolean> loading = prop(false);

    /** Why the figures did not come. */
    public final ErrorProp<Message> error = errorProp();

    /** A card to the end of the stack. */
    public final EventOf<DashboardCardKind> onAddCard = eventOf(1, FormParam.asEnum("p.card", DashboardCardKind.class));

    public final Event onResetCards = event(2);

    public final Event onRetry = event(3);
}
