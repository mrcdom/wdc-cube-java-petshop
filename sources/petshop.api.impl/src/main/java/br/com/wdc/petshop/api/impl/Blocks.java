package br.com.wdc.petshop.api.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Function;

/** Reads everything a fetch answers, block by block of the repositories' row cap, until a block comes short. */
public final class Blocks {

    /** The repositories' row cap: the most a fetch brings at once. */
    public static final int SIZE = 1000;

    private Blocks() {
    }

    /** Every row {@code fetch} answers, given the offset and the limit of each block. */
    public static <E> List<E> all(BiFunction<Integer, Integer, List<E>> fetch) {
        var rows = new ArrayList<E>();
        for (var offset = 0;; offset += SIZE) {
            var block = fetch.apply(offset, SIZE);
            rows.addAll(block);
            if (block.size() < SIZE) {
                return rows;
            }
        }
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
