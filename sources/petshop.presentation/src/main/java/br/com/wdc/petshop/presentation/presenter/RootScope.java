package br.com.wdc.petshop.presentation.presenter;

import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.i18n.Message;

/**
 * What the page draws ({@link RootPresenter}): the door (the sign-in) or the store's shell; a dialog place over it (the
 * tour, a record's dialog); the application's confirmations and alerts over everything; and the unexpected error of
 * the last action that failed, as a passing notice.
 */
public class RootScope extends Scope {

    public static final String CLASS_ID = "7a1c90e4b2d3";

    /** The scope of the level below: the account's door or the store's shell. */
    public final Prop<Scope> content = prop();

    /** The dialog place on screen, drawn over the content; {@code null} while there is none. */
    public final Prop<Scope> modal = prop();

    /**
     * The confirmation or alert on screen (framework {@code Dialogs}), over the rest; {@code null} while there is none.
     * Kept: a failed navigation does not bring a dialog back.
     */
    public final Prop<Scope> dialog = keptProp(null);

    /** What the last unexpected error says. Kept: a failed navigation does not take back what the user was told. */
    public final Prop<Message> errorMessage = keptProp(null);

    /** Counts the unexpected errors: the view shows a notice each time it changes. Kept, as the message is. */
    public final Prop<Integer> errorSeq = keptProp(0);
}
