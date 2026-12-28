package br.com.wdc.petshop.api.impl;

import java.util.Collection;
import java.util.List;

/**
 * A code from one vocabulary to the other. The domain and the actions' contract each have their own enums (the
 * contract's may hold what the domain does not, as a stock filter's {@code ALERT}); a code the two share has the same
 * name in both.
 */
public final class Codes {

    private Codes() {
    }

    /** The item of {@code type} named as {@code code}; {@code null} for none. */
    public static <T extends Enum<T>> T as(Class<T> type, Enum<?> code) {
        return code == null ? null : Enum.valueOf(type, code.name());
    }

    /** Each item, as {@link #as}; the order kept. */
    public static <T extends Enum<T>> List<T> as(Class<T> type, Collection<? extends Enum<?>> codes) {
        return codes == null ? List.of()
                : codes.stream()
                        .map(code -> as(type, code))
                        .toList();
    }
}
