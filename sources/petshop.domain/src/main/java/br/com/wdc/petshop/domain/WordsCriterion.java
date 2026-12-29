package br.com.wdc.petshop.domain;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;

import br.com.wdc.framework.domain.criteria.Criterion;
import br.com.wdc.framework.domain.criteria.Operator;
import br.com.wdc.framework.domain.exception.InvalidRequestException;

/**
 * A list's text search: each word must appear in one of the entity's searched texts, accents and case aside (its
 * criteria say which texts). The words combine with {@code AND}; after {@code or()}, any of them is enough. A
 * repository compares each word as a folded fragment ({@code containingFolded}).
 *
 * @param <C> the criteria that holds it
 */
public class WordsCriterion<C> extends Criterion<C, String> {

    public WordsCriterion(C owner, String name) {
        super(owner, name);
    }

    // Covariant returns (framework ADR 0136): without them, or() and and() would return Criterion, and a condition
    // would lose words() past them
    @Override
    public WordsCriterion<C> or() {
        super.or();
        return this;
    }

    @Override
    public WordsCriterion<C> and() {
        super.and();
        return this;
    }

    /** Every word of {@code text}, normalized; an empty or blank text adds none. */
    public C words(String text) {
        for (var word : normalize(text == null ? "" : text).split(" ")) {
            if (!word.isEmpty()) {
                eq(word);
            }
        }
        return owner();
    }

    /** The words asked for; another operator than {@code eq} is refused. */
    public List<String> values() {
        return predicates().stream()
                .map(predicate -> {
                    if (predicate.operator() != Operator.EQ || predicate.value() == null) {
                        throw new InvalidRequestException("criterion '" + name() + "': only eq applies");
                    }
                    return predicate.value();
                })
                .toList();
    }

    /** Without accents, in lower case, the spaces folded to one. */
    static String normalize(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFD)
                .replaceAll("[̀-ͯ]", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("\\s+", " ")
                .trim();
    }
}
