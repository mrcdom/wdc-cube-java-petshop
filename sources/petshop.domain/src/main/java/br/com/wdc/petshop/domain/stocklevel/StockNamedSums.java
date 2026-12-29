package br.com.wdc.petshop.domain.stocklevel;

/**
 * The sums of the levels whose product has a name ({@link StockLevelRepository#sumsByName}): its category's or its
 * supplier's, empty for none.
 */
public record StockNamedSums(String name, StockSums sums) {
}
