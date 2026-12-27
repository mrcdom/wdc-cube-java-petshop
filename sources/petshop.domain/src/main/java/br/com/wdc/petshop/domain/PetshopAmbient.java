package br.com.wdc.petshop.domain;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Set;

import br.com.wdc.framework.domain.repository.QueryAmbient;

/**
 * What a repository reads from the request while it reads and writes (framework {@code QueryAmbient}, ADR 0111):
 *
 * <ul>
 * <li>{@code language}: the language of the translated texts. A translated field reads the language's column when it
 * has a text, otherwise the default one (English), and is written to the language's column. A new record also writes
 * the default column.</li>
 * <li>{@code day}: the reference day of the fields derived from the date (a customer's situation).</li>
 * <li>{@code stockUnitId}: the unit whose stock a product's derived stock sums; {@code null} for every unit.</li>
 * </ul>
 *
 * A repository's {@code BEAN} answers in {@link #DEFAULT_LANGUAGE}; {@code with(ambient)} binds a copy to a request's.
 */
public record PetshopAmbient(String language, LocalDate day, Long stockUnitId) implements QueryAmbient {

    /** The default language: the translated texts' own column. */
    public static final String DEFAULT_LANGUAGE = "en-US";

    /** The languages with a column of their own, besides the default one. */
    public static final Set<String> LANGUAGES = Set.of(DEFAULT_LANGUAGE, "pt-BR", "it-IT");

    public PetshopAmbient {
        Objects.requireNonNull(day, "day");
        language = LANGUAGES.contains(language) ? language : DEFAULT_LANGUAGE;
    }

    /** In {@code language}, on {@code day}, over every unit. */
    public static PetshopAmbient of(String language, LocalDate day) {
        return new PetshopAmbient(language, day, null);
    }

    /** The default language, today by {@code clock}. */
    public static PetshopAmbient defaults(Clock clock) {
        return of(DEFAULT_LANGUAGE, LocalDate.now(clock));
    }

    /** The same, with the products' stock summed over {@code unitId} ({@code null}: every unit). */
    public PetshopAmbient withStockUnit(Long unitId) {
        return new PetshopAmbient(this.language, this.day, unitId);
    }

    /** Whether the texts are read and written in the default column only. */
    public boolean inDefaultLanguage() {
        return DEFAULT_LANGUAGE.equals(this.language);
    }
}
