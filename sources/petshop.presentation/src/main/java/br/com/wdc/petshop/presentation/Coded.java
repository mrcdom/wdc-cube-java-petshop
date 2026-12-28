package br.com.wdc.petshop.presentation;

/**
 * A constant the address or the browser's store writes by its code ({@code ?cf-tab=pets}, the theme {@code dark}),
 * which the user may type or an older page may have kept; the view contract carries its name, as every enum's
 * (framework ADR 0123, pet shop D61).
 */
public interface Coded {

    /** As the address and the store say it. */
    String code();

    /** The constant of {@code type} whose code is {@code code}; {@code null} for none: an address is the user's to type. */
    static <E extends Enum<E> & Coded> E of(Class<E> type, String code) {
        if (code == null) {
            return null;
        }
        var text = code.strip();
        for (var constant : type.getEnumConstants()) {
            if (constant.code()
                    .equals(text)) {
                return constant;
            }
        }
        return null;
    }

    /** The constant of {@code type} whose code is {@code code}; {@code fallback} for none. */
    static <E extends Enum<E> & Coded> E of(Class<E> type, String code, E fallback) {
        var constant = of(type, code);
        return constant == null ? fallback : constant;
    }

    /** What the address writes for {@code value}: its code, and nothing for none or the default it goes back to. */
    static String inAddress(Coded value, Coded byDefault) {
        return value == null || value == byDefault ? null : value.code();
    }
}
