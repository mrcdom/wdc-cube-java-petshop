package br.com.wdc.petshop.domain.sale;

import java.time.LocalDate;

/**
 * The sales of a day, unit and seller ({@link SaleRepository#totalsByDay}): what the sales reports and the dashboard
 * sum.
 *
 * @param sellerId    0 when the sale has no seller
 * @param firstSaleId the group's smallest sale key: lets the caller keep the order the sellers first appear in
 */
public record SaleDayTotals(LocalDate day, long unitId, long sellerId, long count, long total, long firstSaleId) {
}
