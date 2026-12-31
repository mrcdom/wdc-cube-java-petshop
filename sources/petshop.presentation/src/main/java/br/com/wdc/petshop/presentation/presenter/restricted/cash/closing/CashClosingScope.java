package br.com.wdc.petshop.presentation.presenter.restricted.cash.closing;

import java.util.List;

import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.EventOf2;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.i18n.Message;
import br.com.wdc.petshop.presentation.presenter.restricted.cash.CashScope.MethodLine;

/**
 * The closing of today's register ({@link CashClosingPresenter}), in steps: the count of the bills and coins, the check
 * against the expected, the discrepancy (acknowledged when there is one) and the confirmation.
 */
public class CashClosingScope extends Scope {

    public static final String CLASS_ID = "b700ec8c4d7f";

    /** The step, 1 to {@link CashClosingKeys#STEPS}. */
    public final Prop<Integer> step = prop("step", 1);

    public final Prop<Boolean> loading = prop("loading", false);

    /** Why it cannot close: the load, no register open today, the server's refusal. */
    public final Prop<Message> error = prop("error");

    /** In cents. */
    public final Prop<Integer> opening = prop("opening", 0);

    public final Prop<Integer> cashSales = prop("cashSales", 0);

    public final Prop<Integer> topUps = prop("topUps", 0);

    public final Prop<Integer> withdrawals = prop("withdrawals", 0);

    public final Prop<Integer> expected = prop("expected", 0);

    /** What the other methods brought in. */
    public final Prop<List<MethodLine>> methods = prop("methods", List.of());

    /** The bills and coins counted, in cents, the largest first. */
    public final Prop<List<Integer>> denominations = prop("denominations", CashClosingPresenter.DENOMINATIONS);

    /** How many of each, in {@link #denominations}' order. */
    public final Prop<List<Integer>> counts = prop("counts", CashClosingPresenter.noCounts());

    /** The cash counted, in cents. */
    public final Prop<Integer> counted = prop("counted", 0);

    /** Counted less expected, in cents. */
    public final Prop<Integer> difference = prop("difference", 0);

    /** The discrepancy is acknowledged: needed to go on when there is one. */
    public final Prop<Boolean> acknowledged = prop("acknowledged", false);

    /** Closes even with draft sales on the day (asked once the server warns). */
    public final Prop<Boolean> force = prop("force", false);

    /** The server's word on the day's draft sales; {@code null}: none. */
    public final Prop<Message> draftsWarning = prop("draftsWarning");

    /** What a step is missing to go on; {@code null}: nothing. */
    public final Prop<Message> stepError = prop("stepError");

    public final Prop<Boolean> canConfirm = prop("canConfirm", false);

    /** Goes to a step, 1 to {@link CashClosingKeys#STEPS}; past the discrepancy, once it is acknowledged. */
    public final EventOf<Integer> onGoStep = eventOf(1, FormParam.asInt("p.step"));

    /** How many of a bill or coin, as the user types it: its position and the text. */
    public final EventOf2<Integer, String> onCount = silentEventOf2(2, FormParam.asInt("p.index"), FormParam.asString(
            "p.count"));

    public final EventOf<Boolean> onAcknowledge = eventOf(3, FormParam.of("p.acknowledged", value -> Boolean.TRUE
            .equals(value) || "true".equals(String.valueOf(value))));

    public final EventOf<Boolean> onForce = eventOf(4, FormParam.of("p.force", value -> Boolean.TRUE.equals(value)
            || "true".equals(String.valueOf(value))));

    /** Counts again, from zero. */
    public final Event onClear = event(5);

    public final Event onConfirm = event(6);

    /** Back to the register, as it is (the count is kept). */
    public final Event onClose = event(7);
}
