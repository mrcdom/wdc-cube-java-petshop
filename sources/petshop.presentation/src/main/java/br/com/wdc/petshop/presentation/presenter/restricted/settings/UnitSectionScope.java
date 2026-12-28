package br.com.wdc.petshop.presentation.presenter.restricted.settings;

import br.com.wdc.framework.cube.ErrorProp;
import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.i18n.Message;

/** The store's details ({@link UnitSectionPresenter}): its name and monthly goal; its city and state, read only. */
public class UnitSectionScope extends Scope {

    public static final String CLASS_ID = "142870d2795d";

    public final Prop<Boolean> loading = prop(true);

    public final Prop<Boolean> ready = prop(false);

    public final ErrorProp<Message> error = errorProp();

    public final Event onRetry = event(1);

    /** How the last save went, and whether it failed (kept: a failed navigation keeps it). */
    public final Prop<Message> message = keptProp(null);

    public final Prop<Boolean> messageIsError = keptProp(false);

    public final Prop<Boolean> saving = prop(false);

    /** As typed. */
    public final Prop<String> name = prop("");

    public final Prop<String> city = prop("");

    public final Prop<String> state = prop("");

    /** The monthly goal in reais, as typed ({@code 180000.00}). */
    public final Prop<String> goal = prop("");

    /** The name and the goal as typed: silent. */
    public final EventOf<String> onSyncName = eventOf(2, FormParam.asString("p.text"));

    public final EventOf<String> onSyncGoal = eventOf(3, FormParam.asString("p.text"));

    public final Event onSave = event(4);
}
