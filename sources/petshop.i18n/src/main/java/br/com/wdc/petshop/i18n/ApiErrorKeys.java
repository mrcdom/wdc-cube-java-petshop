package br.com.wdc.petshop.i18n;

/**
 * The catalog key of an action's error: {@code apiError.<subject>.<name>}, the name in camelCase
 * ({@code catalog.EAN_TAKEN} → {@code apiError.catalog.eanTaken}). The presentation words a refusal by it, and an
 * action that answers an error as text (an import's line) too.
 */
public final class ApiErrorKeys {

    public static final String PREFIX = "apiError.";

    private ApiErrorKeys() {
    }

    /** The catalog key of an error code ({@code subject.NAME}). */
    public static String keyOf(String code) {
        var dot = code.lastIndexOf('.');
        return PREFIX + code.substring(0, dot + 1) + lowerCamel(code.substring(dot + 1));
    }

    private static String lowerCamel(String name) {
        var out = new StringBuilder(name.length());
        var upper = false;
        for (var c : name.toCharArray()) {
            if (c == '_') {
                upper = true;
            } else {
                out.append(upper ? Character.toUpperCase(c) : Character.toLowerCase(c));
                upper = false;
            }
        }
        return out.toString();
    }
}
