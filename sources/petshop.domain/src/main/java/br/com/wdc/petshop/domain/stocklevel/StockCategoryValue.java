package br.com.wdc.petshop.domain.stocklevel;

/**
 * The stock's value of a category ({@link StockLevelRepository#valueByCategory}): its products' positive quantities
 * times their cost, in cents.
 */
public record StockCategoryValue(long categoryId, long value) {
}
