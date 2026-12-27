package br.com.wdc.petshop.domain.sale;

/** How a sale is paid. */
public enum PaymentMethod {
    CASH,
    PIX,
    DEBIT,
    CREDIT,
    /** On the customer's account: it becomes a debt. */
    ON_ACCOUNT
}
