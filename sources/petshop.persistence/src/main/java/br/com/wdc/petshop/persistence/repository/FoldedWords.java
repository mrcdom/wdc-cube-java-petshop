package br.com.wdc.petshop.persistence.repository;

import java.util.List;
import java.util.function.Function;

import org.jooq.Condition;
import org.jooq.Field;
import org.jooq.impl.DSL;

import br.com.wdc.framework.domain.criteria.TextCriterion;
import br.com.wdc.framework.jooq.CriterionTranslator;
import br.com.wdc.petshop.domain.WordsCriterion;

/**
 * A list's text search in the query (the TypeScript pet shop's {@code folded_words.ts}): each word of a
 * {@link WordsCriterion} anywhere in one of the entity's texts, accents and case aside, as the framework's folded
 * pattern ({@code wdc_fold(text) LIKE wdc_fold('%word%')}, which the trigram indexes answer). The words combine with
 * {@code AND} (after {@code or()}, any of them); the texts of a word, with {@code OR}.
 */
final class FoldedWords {

    private FoldedWords() {
    }

    /** The word anywhere in {@code text}, accents and case aside. */
    static Condition containsFolded(Field<String> text, String word) {
        var criterion = new TextCriterion<Object>(null, "search");
        criterion.containingFolded(word);
        return CriterionTranslator.translate(text, criterion);
    }

    /** Each word of {@code criterion} in one of the texts {@code textsOf(word)} answers; no condition when unset. */
    static Condition of(WordsCriterion<?> criterion, Function<String, List<Condition>> textsOf) {
        if (!criterion.isSet()) {
            return DSL.noCondition();
        }
        var each = criterion.values()
                .stream()
                .map(word -> DSL.or(textsOf.apply(word)))
                .toList();
        return criterion.disjunctive() ? DSL.or(each) : DSL.and(each);
    }
}
