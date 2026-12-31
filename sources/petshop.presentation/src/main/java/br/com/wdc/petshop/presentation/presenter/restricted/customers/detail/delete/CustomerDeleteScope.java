package br.com.wdc.petshop.presentation.presenter.restricted.customers.detail.delete;

import br.com.wdc.framework.cube.ErrorProp;
import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.i18n.Message;

/** The confirmation of a customer's deletion, a dialog over the record. */
public class CustomerDeleteScope extends Scope {

    public static final String CLASS_ID = "e1f04a8c37d6";

    /** The question, naming the customer and their pets; {@code null} until the customer comes. */
    public final Prop<Message> question = prop("question");

    /** The profile deletes customers. */
    public final Prop<Boolean> allowed = prop("allowed", false);

    /** Why the deletion was refused: kept, so a failed trip does not take the explanation back. */
    public final ErrorProp<Message> error = errorProp("error");

    /** Deletes for good. */
    public final Event onConfirm = event(1);

    /** Back to the record, as it was. */
    public final Event onClose = event(2);
}
