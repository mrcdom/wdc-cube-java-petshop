package br.com.wdc.petshop.persistence.repository;

import java.util.LinkedHashMap;
import java.util.Map;

import org.jooq.Field;
import org.jooq.impl.DSL;

import br.com.wdc.framework.jooq.QueryContext;
import br.com.wdc.petshop.domain.PetshopAmbient;

/**
 * The three columns of a translated text: the default one, in English ({@code NAME}), and one per language
 * ({@code NAME_PT}, {@code NAME_IT}), empty where it is not translated (the TypeScript pet shop's
 * {@code translated_columns.ts}).
 *
 * <ul>
 * <li>A read, and a criterion's comparison, take the ambient's language: the language's column when it has a text,
 * otherwise the default one ({@code COALESCE(NULLIF(NAME_PT, ''), NAME)}).</li>
 * <li>A write goes to the ambient's language's column. A new record also writes the default column, so the other
 * languages do not see it empty.</li>
 * </ul>
 */
public record TranslatedColumns(Field<String> base, Field<String> pt, Field<String> it) {

    /** The text in the query's language (its ambient, {@link PetshopAmbient}, which the query must have). */
    public Field<String> read(QueryContext ctx) {
        return read(ctx.ambient(PetshopAmbient.class));
    }

    /** The text in {@code ambient}'s language. */
    public Field<String> read(PetshopAmbient ambient) {
        var own = own(ambient);
        return own == null ? this.base : DSL.coalesce(DSL.nullif(own, ""), this.base);
    }

    /** The columns a write of {@code value} sets, in {@code ambient}'s language. */
    public Map<Field<?>, Object> write(String value, boolean inserting, PetshopAmbient ambient) {
        var columns = new LinkedHashMap<Field<?>, Object>();
        var own = own(ambient);
        columns.put(own == null ? this.base : own, value);
        if (inserting && own != null) {
            columns.put(this.base, value);
        }
        return columns;
    }

    /** The language's own column; {@code null} for the default language. */
    private Field<String> own(PetshopAmbient ambient) {
        return switch (ambient.language()) {
        case "pt-BR" -> this.pt;
        case "it-IT" -> this.it;
        default -> null;
        };
    }
}
