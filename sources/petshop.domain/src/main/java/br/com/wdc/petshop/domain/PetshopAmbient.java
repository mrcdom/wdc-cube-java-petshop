package br.com.wdc.petshop.domain;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Objects;

import br.com.wdc.framework.domain.repository.QueryAmbient;
import br.com.wdc.petshop.i18n.PetshopMessages.Language;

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
 * A repository's {@code BEAN} answers in the catalog's default language ({@link Language#DEFAULT}); {@code with(ambient)}
 * binds a copy to a request's.
 */
public record PetshopAmbient(Language language, LocalDate day, Long stockUnitId) implements QueryAmbient {

    public PetshopAmbient {
        Objects.requireNonNull(day, "day");
        language = language != null ? language : Language.DEFAULT;
    }

    /** In {@code language}, on {@code day}, over every unit. */
    public static PetshopAmbient of(Language language, LocalDate day) {
        return new PetshopAmbient(language, day, null);
    }

    /** The default language, today by {@code clock}. */
    public static PetshopAmbient defaults(Clock clock) {
        return of(Language.DEFAULT, LocalDate.now(clock));
    }

    /** The same, with the products' stock summed over {@code unitId} ({@code null}: every unit). */
    public PetshopAmbient withStockUnit(Long unitId) {
        return new PetshopAmbient(this.language, this.day, unitId);
    }

    /** Whether the texts are read and written in the default column only. */
    public boolean inDefaultLanguage() {
        return this.language == Language.DEFAULT;
    }
}
