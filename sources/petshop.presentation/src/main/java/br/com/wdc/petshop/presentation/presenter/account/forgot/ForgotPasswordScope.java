package br.com.wdc.petshop.presentation.presenter.account.forgot;

import br.com.wdc.framework.cube.ErrorProp;
import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.i18n.Message;

/** What the recovery of a password draws ({@link ForgotPasswordPresenter}). */
public class ForgotPasswordScope extends Scope {

    public static final String CLASS_ID = "b04f6d2a9e15";

    /** The login: the field starts with it. */
    public final Prop<String> login = prop("login", "");

    /** A request is on its way: the field and the button wait. */
    public final Prop<Boolean> busy = prop("busy", false);

    /** That the instructions were sent. Kept: a failed navigation does not take back what the user was told. */
    public final Prop<Message> sent = keptProp("sent", null);

    /** Why the request failed. */
    public final ErrorProp<Message> error = errorProp("error");

    /** Asks for the instructions, for the login typed. */
    public final EventOf<String> onSend = eventOf(1, FormParam.asString("p.login"));

    /** Back to the sign-in. */
    public final Event onBack = event(2);
}
