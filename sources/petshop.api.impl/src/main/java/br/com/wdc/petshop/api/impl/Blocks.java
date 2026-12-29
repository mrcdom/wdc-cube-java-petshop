package br.com.wdc.petshop.api.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import br.com.wdc.framework.domain.repository.RowCap;

/**
 * Reads the rows of a list of keys, a block of keys at a time, so a long list never makes one huge statement. There is
 * no read of every row of a query: a set bounded by its nature is one fetch, the repositories' cap its guard; one that
 * is not is summed or picked in the database.
 */
public final class Blocks {

    /** The repositories' row cap (the framework's {@link RowCap}): the most keys a block asks. */
    public static final int SIZE = RowCap.MAX_ROWS;

    private Blocks() {
    }

    /**
     * Every row of {@code keys}, asked {@link #SIZE} keys at a time ({@code fetch} reads the rows of a block of keys,
     * {@code key IN (...)}, each key's rows within the cap): a long list never makes one huge statement.
     */
    public static <K, E> List<E> ofKeys(List<K> keys, Function<List<K>, List<E>> fetch) {
        var rows = new ArrayList<E>();
        for (var offset = 0; offset < keys.size(); offset += SIZE) {
            rows.addAll(fetch.apply(keys.subList(offset, Math.min(keys.size(), offset + SIZE))));
        }
        return rows;
    }
}
