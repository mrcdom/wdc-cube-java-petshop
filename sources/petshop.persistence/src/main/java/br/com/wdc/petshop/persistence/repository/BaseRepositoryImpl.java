package br.com.wdc.petshop.persistence.repository;

import java.util.ArrayList;
import java.util.List;
import org.jooq.Condition;
import org.jooq.DSLContext;
import org.jooq.SelectField;
import org.jooq.Table;
import org.jooq.impl.DSL;

import br.com.wdc.framework.domain.criteria.Criteria;
import br.com.wdc.framework.domain.criteria.Criterion;
import br.com.wdc.framework.domain.exception.InvalidRequestException;
import br.com.wdc.petshop.persistence.PetshopDSLContext;

/** What every repository of the pet shop shares: its jOOQ context and the guards of its writes. */
public abstract class BaseRepositoryImpl {

    /** Only a repository extends it. */
    protected BaseRepositoryImpl() {
    }

    protected static DSLContext dsl() {
        return PetshopDSLContext.current();
    }

    /**
     * How many rows of {@code table} each condition picks, in one query: a count filtered by each, over the rows any of
     * them picks. The same numbers as one count per condition, overlapping ones included.
     */
    protected static List<Integer> countEach(DSLContext dsl, Table<?> table, List<Condition> conditions) {
        if (conditions.isEmpty()) {
            return List.of();
        }
        var counts = conditions.stream()
                .<SelectField<?>>map(condition -> DSL.count()
                        .filterWhere(condition))
                .toList();
        var row = dsl.select(counts)
                .from(table)
                .where(DSL.or(conditions))
                .fetchOne();
        var out = new ArrayList<Integer>(conditions.size());
        for (var i = 0; i < conditions.size(); i++) {
            out.add(row == null ? 0 : row.get(i, Integer.class));
        }
        return out;
    }

    /**
     * Refuses a delete whose criteria set none of the entity's own fields: it would translate to no condition, and take
     * every row (framework ADR 0095, 0097).
     */
    protected static void requireFilter(String entity, Criteria criteria) {
        if (criteria == null || criteria.criterions()
                .stream()
                .noneMatch(Criterion::isSet)) {
            throw new InvalidRequestException("delete of " + entity + " without any criterion");
        }
    }

    /** The key of a write that needs one: {@code null} is the caller's mistake. */
    protected static <K> K requireKey(K key, String what) {
        if (key == null) {
            throw new InvalidRequestException(what + " without the key");
        }
        return key;
    }
}
