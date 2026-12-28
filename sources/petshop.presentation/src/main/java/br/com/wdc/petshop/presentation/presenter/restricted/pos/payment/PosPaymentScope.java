package br.com.wdc.petshop.presentation.presenter.restricted.pos.payment;

import java.util.List;

import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.api.sale.SaleStructs.PaymentMethod;
import br.com.wdc.petshop.i18n.Message;

/**
 * The payment of the point of sale's draft, in a dialog over the cart ({@link PosPaymentPresenter}): the method, the
 * installments on credit, the cash received and its change, and the issuer's wait while it authorizes.
 */
public class PosPaymentScope extends Scope {

    public static final String CLASS_ID = "faf815cf263b";

    /** The draft; {@code null} when the address carries none. */
    public final Prop<Long> sale = prop();

    /** CASH, PIX, DEBIT, CREDIT or ON_ACCOUNT; {@code null}: none chosen. */
    public final Prop<PaymentMethod> method = prop();

    /** The methods, in their order. */
    public final Prop<List<PaymentMethod>> methods = prop(List.of());

    public final Prop<Boolean> loading = prop(false);

    /** Why it cannot be paid: the load, the card declined, the server's refusal. */
    public final Prop<Message> error = prop();

    /** In cents. */
    public final Prop<Integer> total = prop(0);

    public final Prop<Integer> itemCount = prop(0);

    /** Empty for none. */
    public final Prop<String> customerName = prop("");

    /** On credit: 1 up to {@link #maxInstallments}. */
    public final Prop<Integer> installments = prop(1);

    /** The most installments the total allows (each at least R$ 10.00, up to 12). */
    public final Prop<Integer> maxInstallments = prop(1);

    /** The cash received, as typed. */
    public final Prop<String> received = prop("");

    /** What still keeps it from being confirmed; {@code null}: nothing. */
    public final Prop<Message> blocker = prop();

    public final Prop<Boolean> canConfirm = prop(false);

    /** The issuer is authorizing: the progress window shows. */
    public final Prop<Boolean> authorizing = prop(false);

    /** How far the authorization got, 0 to 1. */
    public final Prop<Double> progress = prop(0.0);

    /** Chooses a method. */
    public final EventOf<PaymentMethod> onMethod = eventOf(1, FormParam.asEnum("p.method", PaymentMethod.class));

    /** Chooses the installments, 1 up to the most. */
    public final EventOf<Integer> onInstallments = eventOf(2, FormParam.asInt("p.installments"));

    /** The cash received, as the user types it. */
    public final EventOf<String> onSyncReceived = silentEventOf(3, FormParam.asString("p.received"));

    public final Event onConfirm = event(4);

    /** Back to the cart, as it is. */
    public final Event onClose = event(5);
}
