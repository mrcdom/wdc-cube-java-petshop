package br.com.wdc.petshop.scripts.database;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import org.jooq.DSLContext;
import org.jooq.Field;
import org.jooq.Table;

/**
 * Loads generated rows in batches: multi-row inserts of at most {@link #CHUNK} rows (PostgreSQL's parameters bound).
 */
final class SeedLoad {

    static final int CHUNK = 1000;

    private SeedLoad() {
    }

    /** Inserts {@code rows} into {@code columns} of {@code table}, each row's values by {@code values}. */
    static <T> int rows(DSLContext dsl, Table<?> table, List<Field<?>> columns, List<T> rows,
            Function<T, List<Object>> values) {
        var inserted = 0;
        for (var from = 0; from < rows.size(); from += CHUNK) {
            var chunk = rows.subList(from, Math.min(rows.size(), from + CHUNK));
            var step = dsl.insertInto(table, columns);
            for (var row : chunk) {
                step = step.values(new ArrayList<>(values.apply(row)));
            }
            inserted += step.execute();
        }
        return inserted;
    }

    /** Sets {@code sequence} after the highest key of {@code table}. */
    static void sequenceAfter(DSLContext dsl, String sequence, String table) {
        dsl.execute("SELECT setval('" + sequence + "', GREATEST(1, (SELECT coalesce(max(id), 0) FROM " + table + ")), "
                + "(SELECT count(*) > 0 FROM " + table + "))");
    }
}
