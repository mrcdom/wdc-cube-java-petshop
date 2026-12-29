package br.com.wdc.petshop.tests;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;

import br.com.wdc.framework.domain.repository.RowCap;

/** For a test that checks every row of a table against a rule: the rows, page by page of the repositories' cap. */
final class TestRows {

    private TestRows() {
    }

    /** Every row {@code fetch} answers, given the offset and the limit of each page. */
    static <E> List<E> all(BiFunction<Integer, Integer, List<E>> fetch) {
        var rows = new ArrayList<E>();
        for (var offset = 0;; offset += RowCap.MAX_ROWS) {
            var page = fetch.apply(offset, RowCap.MAX_ROWS);
            rows.addAll(page);
            if (page.size() < RowCap.MAX_ROWS) {
                return rows;
            }
        }
    }
}
