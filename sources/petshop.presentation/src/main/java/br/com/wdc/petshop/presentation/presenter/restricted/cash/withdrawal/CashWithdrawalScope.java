package br.com.wdc.petshop.presentation.presenter.restricted.cash.withdrawal;

import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.api.cash.CashStructs.CashMovementKind;
import br.com.wdc.petshop.i18n.Message;

/** A withdrawal or a top-up of today's register ({@link CashWithdrawalPresenter}): the kind, the amount and the note. */
public class CashWithdrawalScope extends Scope {

    public static final String CLASS_ID = "6d8bddd2c849";

    /** WITHDRAWAL or TOP_UP. */
    public final Prop<CashMovementKind> kind = prop(CashMovementKind.WITHDRAWAL);

    /** The amount, as typed. */
    public final Prop<String> amount = prop("");

    /** The note, as typed, up to 200 letters. */
    public final Prop<String> note = prop("");

    /** The cash the drawer holds now (a withdrawal's ceiling), in cents; {@code null}: no register open today. */
    public final Prop<Integer> drawer = prop();

    /** What the drawer holds after it, in cents; {@code null}: no amount, or below zero. */
    public final Prop<Integer> after = prop();

    /** What is wrong with the amount; {@code null}: nothing. */
    public final Prop<Message> amountError = prop();

    public final Prop<Boolean> canSave = prop(false);

    /** Why it was refused, or why it cannot be. */
    public final Prop<Message> error = prop();

    public final EventOf<CashMovementKind> onKind = eventOf(1, FormParam.asEnum("p.kind", CashMovementKind.class));

    public final EventOf<String> onSyncAmount = silentEventOf(2, FormParam.asString("p.amount"));

    public final EventOf<String> onSyncNote = silentEventOf(3, FormParam.asString("p.note"));

    public final Event onSave = event(4);

    /** Back to the register, as it is. */
    public final Event onClose = event(5);
}
