package br.com.wdc.petshop.domain.sale;



/** A payment of a sale: a child of the sale, written with it. */
public class SalePayment {

    private Sale sale;

    public Sale sale() {
        return sale;
    }

    public SalePayment withSale(Sale sale) {
        this.sale = sale;
        return this;
    }

    /** Its place in the list, from 1. */
    private Integer position;

    public Integer position() {
        return position;
    }

    public SalePayment withPosition(Integer position) {
        this.position = position;
        return this;
    }

    private PaymentMethod method;

    public PaymentMethod method() {
        return method;
    }

    public SalePayment withMethod(PaymentMethod method) {
        this.method = method;
        return this;
    }

    /** In cents. */
    private Integer amount;

    public Integer amount() {
        return amount;
    }

    public SalePayment withAmount(Integer amount) {
        this.amount = amount;
        return this;
    }

    private Integer installments;

    public Integer installments() {
        return installments;
    }

    public SalePayment withInstallments(Integer installments) {
        this.installments = installments;
        return this;
    }
}
