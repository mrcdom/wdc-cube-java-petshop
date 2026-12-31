package br.com.wdc.petshop.presentation.presenter.restricted.pos.receipt;

import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.i18n.Message;

/** The receipt of a sale the point of sale just took, to print ({@link PosReceiptPresenter}). */
public class PosReceiptScope extends Scope {

    public static final String CLASS_ID = "be2ad43840a1";

    /** The sale; {@code null} when the address carries none. */
    public final Prop<Long> receiptSale = prop("receiptSale");

    public final Prop<Boolean> loading = prop("loading", false);

    public final Prop<Message> error = prop("error");

    /** The receipt, a whole HTML document (the server's); empty until it comes. */
    public final Prop<String> html = prop("html", "");

    /** Closes the receipt: back to the point of sale, ready for the next sale. */
    public final Event onClose = event(1);

    public final Event onRetry = event(2);
}
