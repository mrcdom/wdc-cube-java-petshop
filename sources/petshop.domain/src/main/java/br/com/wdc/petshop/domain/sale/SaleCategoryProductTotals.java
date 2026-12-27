package br.com.wdc.petshop.domain.sale;

/** A product's items within its top category ({@link SaleRepository#topProductsByCategory}). */
public record SaleCategoryProductTotals(long categoryId, long productId, long quantity, long revenue) {
}
