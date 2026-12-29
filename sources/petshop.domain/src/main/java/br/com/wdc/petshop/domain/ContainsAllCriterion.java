package br.com.wdc.petshop.domain;

import java.util.List;

import br.com.wdc.framework.domain.criteria.Criterion;
import br.com.wdc.framework.domain.criteria.Operator;
import br.com.wdc.framework.domain.exception.InvalidRequestException;

/**
 * A criterion over a list field (a product's tags): each {@code eq} asks that the list holds the value, and they
 * combine with {@code AND} (after {@code or()}, any of them). No other operator applies.
 *
 * @param <C> the criteria that holds it
 * @param <T> the type of the list's items
 */
public class ContainsAllCriterion<C, T> extends Criterion<C, T> {

    public ContainsAllCriterion(C owner, String name) {
        super(owner, name);
    }

    // Covariant returns (framework ADR 0136): without them, or() and and() would return Criterion, and a condition
    // would lose all() past them
    @Override
    public ContainsAllCriterion<C, T> or() {
        super.or();
        return this;
    }

    @Override
    public ContainsAllCriterion<C, T> and() {
        super.and();
        return this;
    }

    /** The list holds every one of {@code values}; {@code null} or none adds nothing. */
    public C all(Iterable<T> values) {
        if (values != null) {
            for (var value : values) {
                eq(value);
            }
        }
        return owner();
    }

    /** The values asked for; another operator than {@code eq} is refused. */
    public List<T> values() {
        return predicates().stream()
                .map(predicate -> {
                    if (predicate.operator() != Operator.EQ || predicate.value() == null) {
                        throw new InvalidRequestException("criterion '" + name() + "': only eq applies");
                    }
                    return predicate.value();
                })
                .toList();
    }
}
