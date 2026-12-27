package br.com.wdc.petshop.domain.stockmovement;

/** What moved the stock. */
public enum StockMovementKind {
    /** A receipt (an order received). */
    IN,
    /** An output (a sale). */
    OUT,
    /** An inventory adjustment, up or down. */
    ADJUSTMENT
}
