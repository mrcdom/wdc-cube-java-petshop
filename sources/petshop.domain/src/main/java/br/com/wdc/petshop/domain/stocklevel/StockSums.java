package br.com.wdc.petshop.domain.stocklevel;

/**
 * The sums of the levels a criteria picks ({@link StockLevelRepository#sumsEach},
 * {@link StockLevelRepository#sumsByName}).
 *
 * @param count      how many levels
 * @param quantity   the sum of their quantities (may be negative)
 * @param shortage   the sum of what each misses to its minimum, never below 0 each
 * @param value      the sum of each positive quantity times its product's cost, in cents
 * @param alerts     how many are out of stock or below the minimum
 * @param outOfStock how many are out of stock (0 or less)
 */
public record StockSums(int count, long quantity, long shortage, long value, int alerts, int outOfStock) {

    /** No level. */
    public static final StockSums NONE = new StockSums(0, 0, 0, 0, 0, 0);
}
