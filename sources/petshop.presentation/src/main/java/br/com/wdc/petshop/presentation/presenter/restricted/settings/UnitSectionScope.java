package br.com.wdc.petshop.presentation.presenter.restricted.settings;

import br.com.wdc.framework.cube.ErrorProp;
import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.FieldProp;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.i18n.Message;

/** The store's details ({@link UnitSectionPresenter}): its name and monthly goal; its city and state, read only. */
public class UnitSectionScope extends Scope {

    public static final String CLASS_ID = "142870d2795d";

    public final Prop<Boolean> loading = prop("loading", true);

    public final Prop<Boolean> ready = prop("ready", false);

    public final ErrorProp<Message> error = errorProp("error");

    public final Event onRetry = event(1);

    /** How the last save went, and whether it failed (kept: a failed navigation keeps it). */
    public final Prop<Message> message = keptProp("message", null);

    public final Prop<Boolean> messageIsError = keptProp("messageIsError", false);

    public final Prop<Boolean> saving = prop("saving", false);

    /** As typed. */
    public final FieldProp<String> name = field(FormParam.asString("name"), "");

    public final Prop<String> city = prop("city", "");

    public final Prop<String> state = prop("state", "");

    /** The monthly goal in reais, as typed ({@code 180000.00}). */
    public final FieldProp<String> goal = field(FormParam.asString("goal"), "");

    public final Event onSave = event(4);
}
