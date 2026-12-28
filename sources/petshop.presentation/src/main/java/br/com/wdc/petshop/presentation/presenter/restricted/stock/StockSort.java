package br.com.wdc.petshop.presentation.presenter.restricted.stock;

/** The fields the stock's list orders by, the screen's own: it orders the rows the action brought. */
public enum StockSort {

    /** The product's SKU. */
    SKU,

    /** The product's name. */
    PRODUCT_NAME,

    /** Its category's name. */
    CATEGORY_NAME,

    /** Its supplier's name. */
    SUPPLIER_NAME,

    /** The quantity in stock. */
    QUANTITY,

    /** The minimum to keep. */
    MINIMUM,

    /** What is missing to the minimum. */
    SHORTAGE,

    /** How the stock stands, the most severe last. */
    STATUS,

    /** The unit cost. */
    COST,

    /** The stock's value. */
    VALUE,

    /** The batch. */
    BATCH,

    /** When it expires, the never expiring last. */
    EXPIRES;
}
