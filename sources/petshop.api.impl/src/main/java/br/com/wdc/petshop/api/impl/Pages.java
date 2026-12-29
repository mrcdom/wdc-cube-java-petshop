package br.com.wdc.petshop.api.impl;

/**
 * A page of a list: its size, and the page asked brought into range (past the last, the last), from the total.
 *
 * @param page       the page, from 0
 * @param size       how many rows a page has
 * @param totalPages how many pages there are
 */
public record Pages(int page, int size, int totalPages) {

    /** The page {@code asked} of {@code total} rows, {@code size} a page ({@code null}: {@code defaultSize}). */
    public static Pages of(Integer asked, Integer size, int defaultSize, int total) {
        var rows = size == null ? defaultSize : size;
        var totalPages = (total + rows - 1) / rows;
        // an empty list's page is the first: the lower bound wins, which Math.clamp refuses
        var page = Math.max(0, Math.min(asked == null ? 0 : asked, totalPages - 1)); // NOSONAR java:S6885
        return new Pages(page, rows, totalPages);
    }

    /** The first row of the page. */
    public int offset() {
        return this.page * this.size;
    }
}
