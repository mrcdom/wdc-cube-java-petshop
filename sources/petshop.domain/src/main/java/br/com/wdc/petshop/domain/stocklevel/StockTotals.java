package br.com.wdc.petshop.domain.stocklevel;

/**
 * The sums of a product's stock levels, in the units the criteria picked
 * ({@link StockLevelRepository#totalsByProduct}).
 *
 * @param quantity the sum of the quantities (may be negative)
 * @param positive the sum of the positive quantities: the stock that holds value
 */
public record StockTotals(long productId, long quantity, long minimum, long positive) {
}
