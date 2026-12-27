package br.com.wdc.petshop.domain.sale;

import java.util.List;

/** The sums of a sale. */
public final class SaleTotals {

    private SaleTotals() {
    }

    /** The total of the items: each one's price times its quantity, less its discount. */
    public static int totalOf(List<SaleItem> items) {
        var total = 0;
        for (var item : items) {
            total += item.price() * item.quantity() - item.discount();
        }
        return total;
    }

    /** The cash a sale puts into the drawer: its cash payments, when it is paid. */
    public static int cashOf(Sale sale) {
        if (sale.status() != SaleStatus.PAID || sale.payments() == null) {
            return 0;
        }
        var cash = 0;
        for (var payment : sale.payments()) {
            if (payment.method() == PaymentMethod.CASH) {
                cash += payment.amount();
            }
        }
        return cash;
    }
}
