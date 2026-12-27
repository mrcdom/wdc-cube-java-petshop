package br.com.wdc.petshop.domain.sale;

/** The payments of a method ({@link SaleRepository#paymentTotals}). */
public record SalePaymentTotals(PaymentMethod method, long amount) {
}
