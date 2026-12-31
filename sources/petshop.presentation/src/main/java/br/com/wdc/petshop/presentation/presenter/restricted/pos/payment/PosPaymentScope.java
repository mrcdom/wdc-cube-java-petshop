package br.com.wdc.petshop.presentation.presenter.restricted.pos.payment;

import java.util.List;

import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.FieldProp;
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
    public final Prop<Long> sale = prop("sale");

    /** CASH, PIX, DEBIT, CREDIT or ON_ACCOUNT; {@code null}: none chosen. */
    public final Prop<PaymentMethod> method = prop("method");

    /** The methods, in their order. */
    public final Prop<List<PaymentMethod>> methods = prop("methods", List.of());

    public final Prop<Boolean> loading = prop("loading", false);

    /** Why it cannot be paid: the load, the card declined, the server's refusal. */
    public final Prop<Message> error = prop("error");

    /** In cents. */
    public final Prop<Integer> total = prop("total", 0);

    public final Prop<Integer> itemCount = prop("itemCount", 0);

    /** Empty for none. */
    public final Prop<String> customerName = prop("customerName", "");

    /** On credit: 1 up to {@link #maxInstallments}. */
    public final Prop<Integer> installments = prop("installments", 1);

    /** The most installments the total allows (each at least R$ 10.00, up to 12). */
    public final Prop<Integer> maxInstallments = prop("maxInstallments", 1);

    /** The cash received, as typed. */
    public final FieldProp<String> received = liveField(3, FormParam.asString("received"), "");

    /** What still keeps it from being confirmed; {@code null}: nothing. */
    public final Prop<Message> blocker = prop("blocker");

    public final Prop<Boolean> canConfirm = prop("canConfirm", false);

    /** The issuer is authorizing: the progress window shows. */
    public final Prop<Boolean> authorizing = prop("authorizing", false);

    /** How far the authorization got, 0 to 1. */
    public final Prop<Double> progress = prop("progress", 0.0);

    /** Chooses a method. */
    public final EventOf<PaymentMethod> onMethod = eventOf(1, FormParam.asEnum("p.method", PaymentMethod.class));

    /** Chooses the installments, 1 up to the most. */
    public final EventOf<Integer> onInstallments = eventOf(2, FormParam.asInt("p.installments"));

    public final Event onConfirm = event(4);

    /** Back to the cart, as it is. */
    public final Event onClose = event(5);
}
