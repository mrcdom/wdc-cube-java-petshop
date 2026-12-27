package br.com.wdc.petshop.domain.stocklevel;

/** A stock level's key: one level per product in each unit. */
public record StockLevelKey(long productId, long unitId) {
}
