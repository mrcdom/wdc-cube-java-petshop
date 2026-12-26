package br.com.wdc.petshop.presentation.presenter.account.signin;

import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.cube.ErrorProp;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.EventOf2;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.i18n.Message;

/**
 * What the sign-in draws ({@link SignInPresenter}): the login last tried, whether a try is on its way, the outcome,
 * and the demonstration's users (the view words the hint in its language).
 */
public class SignInScope extends Scope {

    public static final String CLASS_ID = "3e8b51c07f92";

    /** The login of the last try: the field starts with it. */
    public final Prop<String> login = prop("");

    /** A try is on its way: the fields and the button wait. */
    public final Prop<Boolean> busy = prop(false);

    /** Why the last try failed, or why the user is back here. */
    public final ErrorProp<Message> error = errorProp();

    /**
     * Where to go once signed in, from the address: control state of the presenter, kept in a prop so a failed
     * navigation brings it back (framework ADR 0037); {@code transient}, so it does not go to the view.
     */
    public final transient Prop<String> next = prop();

    /** The demonstration's password, everyone's. */
    public final Prop<String> demoPassword = prop("");

    /** One user of each profile, for the hint. */
    public final Prop<List<DemoUser>> demoUsers = prop(List.of());

    /** Signs in: the login, and the password, ciphered over the connection. */
    public final EventOf2<String, String> onSignIn = eventOf2(1, FormParam.asString("p.login"),
            FormParam.ciphered("p.password"));

    /** Goes to the recovery of the password, with the login typed so far. */
    public final EventOf<String> onForgot = eventOf(2, FormParam.asString("p.login"));

    /** A user of the demonstration: their login and their profile ({@code MANAGER}, ...). */
    public static final class DemoUser {

        public String login;

        public String profile;

        public DemoUser() {
        }

        public DemoUser(String login, String profile) {
            this.login = login;
            this.profile = profile;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof DemoUser that && Objects.equals(this.login, that.login)
                    && Objects.equals(this.profile, that.profile);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.login, this.profile);
        }
    }
}
