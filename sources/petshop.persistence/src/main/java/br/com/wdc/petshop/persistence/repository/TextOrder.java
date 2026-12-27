package br.com.wdc.petshop.persistence.repository;

import java.util.List;

import org.jooq.Field;
import org.jooq.SortField;
import org.jooq.impl.DSL;

import br.com.wdc.petshop.domain.PetshopAmbient;

/**
 * The sort fields of a term of an ordering ({@code SortTerm}). A text sorts in the ambient's language (pet shop D31),
 * by the language's ICU collation with the numbers in their value ({@code PETSHOP_PT}, ...; migration 10): "1 kg" before
 * "10,1 kg", accents and case only breaking ties; an empty text last, whichever the direction.
 */
final class TextOrder {

    private TextOrder() {
    }

    /** The collation of {@code ambient}'s language. */
    static String collationOf(PetshopAmbient ambient) {
        return switch (ambient.language()) {
        case "pt-BR" -> "petshop_pt";
        case "it-IT" -> "petshop_it";
        default -> "petshop_en";
        };
    }

    /** A value that is no text: its own order. */
    static List<SortField<?>> plain(Field<?> value, boolean descending) {
        return List.of(descending ? value.desc() : value.asc());
    }

    /** {@code text}'s sort fields: the empty ones last, then by the language's collation. */
    static List<SortField<?>> of(Field<String> text, PetshopAmbient ambient, boolean descending) {
        var empty = DSL.field(DSL.coalesce(text, DSL.inline(""))
                .eq(DSL.inline("")));
        var collated = text.collate(collationOf(ambient));
        return List.of(empty.asc(), descending ? collated.desc() : collated.asc());
    }
}
