package br.com.wdc.petshop.domain.sale;

/**
 * The product items of a unit's sales, per product ({@link SaleRepository#productTotals}).
 *
 * @param revenue       the sum of each line's price times its quantity, less its discount
 * @param firstSaleId   with {@code firstPosition}, the product's first line in the unit: lets the caller keep the order
 *                      the products first appear in
 */
public record SaleProductTotals(long unitId, long productId, long lines, long quantity, long revenue, long firstSaleId,
        int firstPosition) {
}
