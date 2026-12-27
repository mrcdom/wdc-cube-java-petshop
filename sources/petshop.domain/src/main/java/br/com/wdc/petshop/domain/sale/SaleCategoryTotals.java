package br.com.wdc.petshop.domain.sale;

/**
 * The product items whose product is under a top category ({@link SaleRepository#categoryTotals}).
 *
 * @param customers how many different customers bought them (the anonymous sales aside)
 */
public record SaleCategoryTotals(long categoryId, long lines, long quantity, long revenue, long customers) {
}
