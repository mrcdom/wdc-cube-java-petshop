package br.com.wdc.petshop.persistence.repository;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;

import org.jooq.DSLContext;
import org.jooq.Field;
import org.jooq.Query;
import org.jooq.Record;
import org.jooq.Select;
import org.jooq.Table;
import org.jooq.TableField;

/**
 * The lists a record owns in a child table (a customer's phones, a pet's weighings): one row per item, by the parent's
 * key and the item's {@code POSITION}, from 1. Written with the parent (the TypeScript pet shop's
 * {@code child_tables.ts}): inserted after it, rewritten whole when they change, deleted before it.
 *
 * @param <R> the child table's record
 */
final class OwnedChildren<R extends Record> {

    private final Table<R> table;

    private final TableField<R, Long> parent;

    private final TableField<R, Integer> position;

    /** A list with no position column (its key is its own, as a holiday's day): the items are rows of the parent. */
    OwnedChildren(Table<R> table, TableField<R, Long> parent) {
        this(table, parent, null);
    }

    OwnedChildren(Table<R> table, TableField<R, Long> parent, TableField<R, Integer> position) {
        this.table = table;
        this.parent = parent;
        this.position = position;
    }

    /**
     * Inserts {@code items} of {@code parentId}, in their order, in one batch: {@code row} gives each one's other
     * columns. Nothing for none.
     */
    <T> void insert(DSLContext dsl, long parentId, List<T> items,
            BiFunction<T, Integer, java.util.Map<Field<?>, Object>> row) {
        if (items == null || items.isEmpty()) {
            return;
        }
        var inserts = new ArrayList<Query>(items.size());
        var order = 0;
        for (var item : items) {
            order++;
            var step = dsl.insertInto(this.table)
                    .set(this.parent, parentId);
            if (this.position != null) {
                step = step.set(this.position, order);
            }
            inserts.add(step.set(row.apply(item, order)));
        }
        // one round trip for the list
        dsl.batch(inserts)
                .execute();
    }

    /** Replaces the list of {@code parentId} with {@code items}. */
    <T> void replace(DSLContext dsl, long parentId, List<T> items,
            BiFunction<T, Integer, java.util.Map<Field<?>, Object>> row) {
        dsl.deleteFrom(this.table)
                .where(this.parent.eq(parentId))
                .execute();
        insert(dsl, parentId, items, row);
    }

    /** Deletes the lists of the parents {@code parentIds} selects. */
    void deleteOf(DSLContext dsl, Select<? extends org.jooq.Record1<Long>> parentIds) {
        dsl.deleteFrom(this.table)
                .where(this.parent.in(parentIds))
                .execute();
    }
}
