package br.com.wdc.petshop.domain.stocklevel;

/** The status of a stock: out of it at zero or below, low under the minimum, else ok. */
public enum StockStatus {
    OK,
    LOW,
    OUT_OF_STOCK;

    /** The status of {@code quantity} against {@code minimum}. */
    public static StockStatus of(int quantity, int minimum) {
        if (quantity <= 0) {
            return OUT_OF_STOCK;
        }
        return quantity < minimum ? LOW : OK;
    }
}
