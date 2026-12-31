package br.com.wdc.petshop.presentation.presenter.restricted.sales.detail;

import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.cube.ErrorProp;
import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.api.sale.SaleStructs.PaymentMethod;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleItemKind;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleStatus;
import br.com.wdc.petshop.i18n.Message;

/**
 * A sale, in a dialog over the sales' list ({@link SaleDetailPresenter}): its header, items and payments, its receipt
 * and its cancellation. The view words and formats what it draws.
 */
public class SaleDetailScope extends Scope {

    public static final String CLASS_ID = "cad1a6345271";

    /** The sale; {@code null} when the address carries none. */
    public final Prop<Long> sale = prop("sale");

    public final Prop<Boolean> loading = prop("loading", false);

    /** Why the sale did not come, or was not cancelled. */
    public final ErrorProp<Message> error = errorProp("error");

    /** When it was made, {@code YYYY-MM-DDTHH:MM}; empty until it comes. */
    public final Prop<String> at = prop("at", "");

    public final Prop<String> unitName = prop("unitName", "");

    public final Prop<String> sellerName = prop("sellerName", "");

    /** Empty for none. */
    public final Prop<String> customerName = prop("customerName", "");

    /** DRAFT, PAID or CANCELLED; {@code null} until it comes. */
    public final Prop<SaleStatus> status = prop("status");

    /** In cents. */
    public final Prop<Integer> total = prop("total", 0);

    public final Prop<List<ItemLine>> items = prop("items", List.of());

    public final Prop<List<PaymentLine>> payments = prop("payments", List.of());

    /** The user may cancel it: a manager, a paid sale. */
    public final Prop<Boolean> canCancel = prop("canCancel", false);

    public final Prop<Boolean> cancelling = prop("cancelling", false);

    /** The receipt, a whole HTML document, while it shows; {@code null}: the items show. */
    public final Prop<String> receiptHtml = prop("receiptHtml");

    /** The receipt is on its way. */
    public final Prop<Boolean> loadingReceipt = prop("loadingReceipt", false);

    /** Back to the list, as it was. */
    public final Event onClose = event(1);

    /** Cancels the sale: a paid one is refunded. */
    public final Event onCancel = event(2);

    public final Event onShowReceipt = event(3);

    /** Back to the items. */
    public final Event onHideReceipt = event(4);

    public final Event onRetry = event(5);

    /** An item of the sale. */
    public static final class ItemLine {

        /** PRODUCT or SERVICE. */
        public SaleItemKind kind;

        public Long refId;

        public String name;

        public Integer quantity;

        /** The unit price, in cents. */
        public Integer price;

        /** In cents. */
        public Integer discount;

        /** In cents. */
        public Integer subtotal;

        public ItemLine() {
        }

        public ItemLine(SaleItemKind kind, Long refId, String name, Integer quantity, Integer price, Integer discount,
                Integer subtotal) {
            this.kind = kind;
            this.refId = refId;
            this.name = name;
            this.quantity = quantity;
            this.price = price;
            this.discount = discount;
            this.subtotal = subtotal;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof ItemLine that && Objects.equals(this.kind, that.kind) && Objects.equals(
                    this.refId, that.refId) && Objects.equals(this.name, that.name)
                    && Objects.equals(this.quantity,
                            that.quantity)
                    && Objects.equals(this.price, that.price) && Objects.equals(
                            this.discount, that.discount)
                    && Objects.equals(this.subtotal, that.subtotal);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.kind, this.refId, this.name, this.quantity, this.price, this.discount,
                    this.subtotal);
        }
    }

    /** A payment of the sale. */
    public static final class PaymentLine {

        /** CASH, PIX, DEBIT, CREDIT or ON_ACCOUNT. */
        public PaymentMethod method;

        /** In cents. */
        public Integer amount;

        public Integer installments;

        public PaymentLine() {
        }

        public PaymentLine(PaymentMethod method, Integer amount, Integer installments) {
            this.method = method;
            this.amount = amount;
            this.installments = installments;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof PaymentLine that && Objects.equals(this.method, that.method) && Objects.equals(
                    this.amount, that.amount) && Objects.equals(this.installments, that.installments);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.method, this.amount, this.installments);
        }
    }
}
